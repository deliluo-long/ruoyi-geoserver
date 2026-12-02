# -*- coding: utf-8 -*-
"""生成 GeoTIFF 栅格数据（游客密度热力模拟）——扬州瘦西湖景区

像素值含义：模拟游客密度（0-255）
  - 8 个监测站点周边高斯扩散（站点在线时长加权）
  - 4 条巡检路线走廊线性衰减叠加
地理参考：ModelTiepoint + ModelPixelScale GeoTIFF 标签（EPSG:4326）
空间范围：与 demo:stations / demo:routes 矢量数据同 bbox（119.40-119.44E, 32.40-32.43N）
"""
import numpy as np
import tifffile
import subprocess
import os

CONTAINER = "geoserver-ai-test"
BASE = "/opt/geoserver/data_dir/data/demo"
LOCAL = r"E:\ai_coding_projects\Ruoyi-geoserver\demo-data"

# ---- 地理参数 ----
LON_MIN, LON_MAX = 119.40, 119.44
LAT_MIN, LAT_MAX = 32.40, 32.43
W, H = 480, 360            # 480x360 像素，约 0.33 角秒/像素

# 站点（与 demo:stations 一致）：经度, 纬度, 权重(在线时长归一)
stations = [
    (119.4210, 32.4165, 720), (119.4268, 32.4130, 1580),
    (119.4152, 32.4210, 0),   (119.4335, 32.4098, 690),
    (119.4118, 32.4180, 950), (119.4120, 32.4250, 2400),
    (119.4085, 32.4225, 330), (119.4180, 32.4095, 0),
]
# 路线折线（与 demo:routes 一致）：[(lon,lat), ...]
routes = [
    [(119.4210, 32.4165), (119.4235, 32.4150), (119.4250, 32.4138), (119.4268, 32.4130)],
    [(119.4180, 32.4095), (119.4185, 32.4120), (119.4200, 32.4140), (119.4210, 32.4165)],
    [(119.4120, 32.4250), (119.4118, 32.4180), (119.4152, 32.4210), (119.4210, 32.4165)],
    [(119.4268, 32.4130), (119.4290, 32.4115), (119.4310, 32.4105), (119.4335, 32.4098)],
]

# ---- 构建密度网格 ----
grid = np.zeros((H, W), dtype=np.float64)
lon_step = (LON_MAX - LON_MIN) / W
lat_step = (LAT_MAX - LAT_MIN) / H
# 像素中心坐标矩阵
lon_c = LON_MIN + (np.arange(W) + 0.5) * lon_step
lat_c = LAT_MAX - (np.arange(H) + 0.5) * lat_step   # 北为上
LON, LAT = np.meshgrid(lon_c, lat_c)

# 1) 站点高斯扩散（经纬度等权近似，sigma ~ 0.004 度）
for lon, lat, hours in stations:
    w = (hours / 2400.0) if hours > 0 else 0.05
    sigma = 0.004
    grid += w * 120.0 * np.exp(-((LON - lon) ** 2 + (LAT - lat) ** 2) / (2 * sigma ** 2))

# 2) 路线走廊叠加（各线段线性衰减）
def seg_dist(px, py, x1, y1, x2, y2):
    """点栅格到线段的最短距离"""
    dx, dy = x2 - x1, y2 - y1
    L2 = dx * dx + dy * dy
    t = np.clip(((px - x1) * dx + (py - y1) * dy) / L2, 0, 1)
    cx, cy = x1 + t * dx, y1 + t * dy
    return np.sqrt((px - cx) ** 2 + (py - cy) ** 2)

for route in routes:
    for (x1, y1), (x2, y2) in zip(route[:-1], route[1:]):
        d = seg_dist(LON, LAT, x1, y1, x2, y2)
        grid += 60.0 * np.exp(-d / 0.002)

grid = np.clip(grid, 0, 255).astype(np.uint8)

# ---- 写 GeoTIFF（完整地理参考: PixelScale + Tiepoint + GeoKey EPSG:4326）----
tiff_path = os.path.join(LOCAL, "visitor_density.tif")
tifffile.imwrite(
    tiff_path,
    grid,
    photometric="minisblack",
    resolution=(1.0 / lon_step, 1.0 / lat_step),  # 像素/度
    extratags=[
        (33550, 12, 3, [lon_step, lat_step, 0.0]),                        # ModelPixelScaleTag
        (33922, 12, 6, [0.0, 0.0, 0.0, LON_MIN, LAT_MAX, 0.0]),           # ModelTiepointTag
        # GeoKeyDirectoryTag(34735) 声明 EPSG:4326 地理坐标系 —— 修复 3857 重投影空白问题
        # [Header v1.1 rev0.0 3组] + (键, 值) 对:
        #   1024 GTModelType = 2 (ModelTypeGeographic 2D)
        #   1025 GTRasterType = 1 (RasterPixelIsArea)
        #   2048 GeographicType = 4326 (WGS84)
        (34735, 3, 10, [1, 1, 0, 3, 1024, 2, 1025, 1, 2048, 4326]),
    ],
)
print(f"write {tiff_path}: {W}x{H}, 值域 [{grid.min()}, {grid.max()}], {os.path.getsize(tiff_path)} bytes")

# ---- 拷贝到容器 ----
r = subprocess.run(["docker", "cp", tiff_path, f"{CONTAINER}:{BASE}/visitor_density.tif"],
                   capture_output=True, text=True, timeout=60)
print(f"cp visitor_density.tif: {'OK' if r.returncode == 0 else r.stderr.strip()}")


def docker(cmd: str) -> str:
    r = subprocess.run(["docker", "exec", CONTAINER, "sh", "-c", cmd],
                       capture_output=True, text=True, timeout=60)
    return (r.stdout + r.stderr).strip()


print(docker(f"ls -la {BASE}/"))
