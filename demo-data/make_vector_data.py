# -*- coding: utf-8 -*-
"""生成 GeoServer properties 数据存储文件（矢量数据）
监测站点（点）+ 巡检路线（线），坐标取扬州瘦西湖周边，EPSG:4326

GeoTools Properties 官方格式（关键，此前用错导致 geometry:null）：
  头行  _=字段:类型,字段:类型,geom:Geometry:srid=4326   （逗号分隔 + 冒号类型声明）
  数据  fid=值|值|值|POINT(...)                          （竖线 | 分隔值，= 只切 fid）
  不允许空行；类型仅支持 Integer/String/Float/Geometry
"""
import subprocess
import os

CONTAINER = "geoserver-ai-test"
BASE = "/opt/geoserver/data_dir/data/demo"
LOCAL = r"E:\ai_coding_projects\Ruoyi-geoserver\demo-data"
os.makedirs(LOCAL, exist_ok=True)

# 1. 监测站点（点）
stations = """_=station_id:String,station_name:String,station_type:String,status:String,online_hours:Integer,geom:Geometry:srid=4326
st001=JS-001|五亭桥监测站|北斗基准站|online|720|POINT(119.4210 32.4165)
st002=JS-002|瘦西湖东门站|巡更终端|online|1580|POINT(119.4268 32.4130)
st003=JS-003|二十四桥站|巡更终端|offline|0|POINT(119.4152 32.4210)
st004=JS-004|天沐温泉站|基站|online|690|POINT(119.4335 32.4098)
st005=JS-005|玉板桥站|基站|online|950|POINT(119.4118 32.4180)
st006=JS-006|大明寺站|北斗基准站|online|2400|POINT(119.4120 32.4250)
st007=JS-007|观音山站|巡更终端|online|330|POINT(119.4085 32.4225)
st008=JS-008|宋夹城站|基站|offline|0|POINT(119.4180 32.4095)
"""

# 2. 巡检路线（线）
routes = """_=route_id:String,route_name:String,patrol_team:String,length_km:Float,geom:Geometry:srid=4326
rt001=R-01|五亭桥环湖线|A组|4.2|LINESTRING(119.4210 32.4165, 119.4235 32.4150, 119.4250 32.4138, 119.4268 32.4130)
rt002=R-02|宋夹城健身线|B组|3.8|LINESTRING(119.4180 32.4095, 119.4185 32.4120, 119.4200 32.4140, 119.4210 32.4165)
rt003=R-03|大明寺文化线|C组|5.1|LINESTRING(119.4120 32.4250, 119.4118 32.4180, 119.4152 32.4210, 119.4210 32.4165)
rt004=R-04|东门迎宾线|A组|2.6|LINESTRING(119.4268 32.4130, 119.4290 32.4115, 119.4310 32.4105, 119.4335 32.4098)
"""


def write_local(name: str, content: str) -> None:
    path = os.path.join(LOCAL, name)
    with open(path, "w", encoding="utf-8", newline="\n") as f:  # 强制 LF 行尾
        f.write(content)
    print(f"write {path}: {len(content)} bytes")


def docker(cmd: str) -> str:
    r = subprocess.run(["docker", "exec", CONTAINER, "sh", "-c", cmd],
                       capture_output=True, text=True, timeout=60)
    return (r.stdout + r.stderr).strip()


def main() -> None:
    for name, content in (("stations.properties", stations),
                          ("routes.properties", routes)):
        write_local(name, content)
        win_path = os.path.join(LOCAL, name)
        r = subprocess.run(["docker", "cp", win_path, f"{CONTAINER}:{BASE}/{name}"],
                           capture_output=True, text=True, timeout=60)
        print(f"cp {name}: {'OK' if r.returncode == 0 else r.stderr.strip()}")
        # docker cp 会保留 \r\n（Windows 写出默认是 CRLF），容器内统一洗成 LF
        print(docker(f"sed -i 's/\\r//g' {BASE}/{name}"))

    print(docker(f"mkdir -p {BASE}"))
    print(docker(f"ls -la {BASE}"))
    print("====头两行预览（应无 ^M）====")
    print(docker(f"head -2 {BASE}/stations.properties"))
    print(docker(f"head -2 {BASE}/routes.properties"))


if __name__ == "__main__":
    main()
