<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryForm" :inline="true" v-show="showSearch">
      <el-form-item label="工作空间" prop="workspace">
        <el-select v-model="queryParams.workspace" placeholder="请选择工作空间" clearable size="small" @change="handleQuery">
          <el-option
            v-for="ws in workspaceList"
            :key="ws.name"
            :label="ws.name"
            :value="ws.name"
          >
            <i class="el-icon-folder-opened" style="color: #409EFF; margin-right: 5px;"></i>
            {{ ws.name }}
          </el-option>
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="el-icon-search" size="mini" @click="handleQuery">搜索</el-button>
        <el-button icon="el-icon-refresh" size="mini" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button
          type="primary"
          plain
          icon="el-icon-plus"
          size="mini"
          @click="handleAddDataStore"
          v-hasPermi="['gis:store:add']"
        >添加矢量存储</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="success"
          plain
          icon="el-icon-plus"
          size="mini"
          @click="handleAddCoverageStore"
          v-hasPermi="['gis:store:add']"
        >添加栅格存储</el-button>
      </el-col>
      <right-toolbar @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="storeList" border stripe>
      <el-table-column label="序号" type="index" width="60" align="center">
        <template slot-scope="scope">
          <i :class="scope.row.type === 'VECTOR' ? 'el-icon-document' : 'el-icon-picture'" 
             :style="{color: scope.row.type === 'VECTOR' ? '#409EFF' : '#67C23A', marginRight: '5px'}"></i>
          {{ scope.$index + 1 }}
        </template>
      </el-table-column>
      <el-table-column label="工作空间" prop="workspaceName" width="120">
        <template slot-scope="scope">
          <el-tag type="info" effect="plain">
            <i class="el-icon-folder" style="margin-right: 3px;"></i>
            {{ scope.row.workspaceName }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="存储名称" prop="name">
        <template slot-scope="scope">
          <el-link type="primary" :icon="scope.row.type === 'VECTOR' ? 'el-icon-document' : 'el-icon-picture'">
            <span style="margin-left: 5px;">{{ scope.row.name }}</span>
          </el-link>
        </template>
      </el-table-column>
      <el-table-column label="类型" prop="type" width="100">
        <template slot-scope="scope">
          <el-tag :type="scope.row.type === 'VECTOR' ? 'primary' : 'success'" effect="dark">
            <i :class="scope.row.type === 'VECTOR' ? 'el-icon-document' : 'el-icon-picture'" style="margin-right: 3px;"></i>
            {{ scope.row.type === 'VECTOR' ? '矢量' : '栅格' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="状态" prop="enabled" width="80">
        <template slot-scope="scope">
          <el-tag :type="scope.row.enabled ? 'success' : 'danger'" size="small">
            <i :class="scope.row.enabled ? 'el-icon-check' : 'el-icon-close'" style="margin-right: 3px;"></i>
            {{ scope.row.enabled ? '启用' : '禁用' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" align="center" class-name="small-padding fixed-width" width="200">
        <template slot-scope="scope">
          <el-button
            size="mini"
            type="text"
            icon="el-icon-view"
            @click="handleView(scope.row)"
            style="color: #409EFF;"
          >详情</el-button>
          <el-button
            size="mini"
            type="text"
            icon="el-icon-delete"
            @click="handleDelete(scope.row)"
            v-hasPermi="['gis:store:remove']"
            style="color: #F56C6C;"
          >删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <pagination
      v-show="total > 0"
      :total="total"
      :page.sync="queryParams.pageNum"
      :limit.sync="queryParams.pageSize"
      @pagination="getList"
    />

    <el-dialog :title="title" :visible.sync="open" width="600px" append-to-body>
      <el-form ref="form" :model="form" :rules="rules" label-width="120px">
        <el-form-item label="存储名称" prop="name">
          <el-input v-model="form.name" placeholder="请输入存储名称" />
        </el-form-item>
        <el-form-item label="存储类型" prop="storeType">
          <el-select v-model="form.storeType" placeholder="请选择存储类型" style="width: 100%">
            <el-option label="Shapefile" value="shapefile" />
            <el-option label="PostGIS" value="postgis" />
            <el-option label="GeoTIFF" value="geotiff" />
            <el-option label="ImageMosaic" value="imagemosaic" />
          </el-select>
        </el-form-item>
        <template v-if="form.storeType === 'shapefile'">
          <el-form-item label="Shapefile路径" prop="shapefilePath">
            <el-input v-model="form.shapefilePath" placeholder="请输入Shapefile绝对路径" />
          </el-form-item>
        </template>
        <template v-if="form.storeType === 'postgis'">
          <el-form-item label="数据库主机" prop="host">
            <el-input v-model="form.host" placeholder="localhost" />
          </el-form-item>
          <el-form-item label="端口" prop="port">
            <el-input v-model="form.port" placeholder="5432" />
          </el-form-item>
          <el-form-item label="数据库名" prop="database">
            <el-input v-model="form.database" placeholder="请输入数据库名" />
          </el-form-item>
          <el-form-item label="用户名" prop="user">
            <el-input v-model="form.user" placeholder="请输入用户名" />
          </el-form-item>
          <el-form-item label="密码" prop="password">
            <el-input v-model="form.password" type="password" placeholder="请输入密码" />
          </el-form-item>
        </template>
        <template v-if="form.storeType === 'geotiff'">
          <el-form-item label="GeoTIFF路径" prop="geotiffPath">
            <el-input v-model="form.geotiffPath" placeholder="请输入GeoTIFF绝对路径" />
          </el-form-item>
        </template>
      </el-form>
      <div slot="footer" class="dialog-footer">
        <el-button type="primary" @click="submitForm">确 定</el-button>
        <el-button @click="cancel">取 消</el-button>
      </div>
    </el-dialog>

    <el-dialog title="存储详情" :visible.sync="viewOpen" width="600px" append-to-body>
      <el-descriptions :column="2" border>
        <el-descriptions-item label="存储名称">{{ viewData.name }}</el-descriptions-item>
        <el-descriptions-item label="工作空间">{{ viewData.workspaceName }}</el-descriptions-item>
        <el-descriptions-item label="类型">
          <el-tag :type="viewData.type === 'VECTOR' ? 'primary' : 'success'">
            {{ viewData.type === 'VECTOR' ? '矢量' : '栅格' }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="状态">
          <el-tag :type="viewData.enabled ? 'success' : 'danger'">
            {{ viewData.enabled ? '启用' : '禁用' }}
          </el-tag>
        </el-descriptions-item>
      </el-descriptions>
    </el-dialog>
  </div>
</template>

<script>
import { listAllStores, delDataStore, delCoverageStore, createShapefileStore, createPostGISStore, createGeoTiffStore } from "@/api/gis/store";
import { listWorkspace } from "@/api/gis/workspace";

export default {
  name: "Store",
  data() {
    return {
      loading: true,
      showSearch: true,
      total: 0,
      storeList: [],
      workspaceList: [],
      title: "",
      open: false,
      viewOpen: false,
      viewData: {},
      queryParams: {
        pageNum: 1,
        pageSize: 10,
        workspace: undefined
      },
      form: {
        name: undefined,
        storeType: undefined,
        shapefilePath: undefined,
        host: undefined,
        port: undefined,
        database: undefined,
        user: undefined,
        password: undefined,
        geotiffPath: undefined,
        mosaicPath: undefined
      },
      rules: {
        name: [
          { required: true, message: "存储名称不能为空", trigger: "blur" }
        ],
        storeType: [
          { required: true, message: "存储类型不能为空", trigger: "change" }
        ]
      }
    };
  },
  created() {
    this.getWorkspaceList();
  },
  methods: {
    getWorkspaceList() {
      listWorkspace().then(response => {
        this.workspaceList = response.rows || [];
        if (this.workspaceList.length > 0) {
          this.queryParams.workspace = this.workspaceList[0].name;
          this.getList();
        }
      });
    },
    getList() {
      if (!this.queryParams.workspace) {
        this.$modal.msgWarning("请先选择工作空间");
        return;
      }
      this.loading = true;
      listAllStores(this.queryParams.workspace).then(response => {
        this.storeList = response.rows;
        this.total = response.total;
        this.loading = false;
      });
    },
    handleQuery() {
      this.queryParams.pageNum = 1;
      this.getList();
    },
    resetQuery() {
      this.resetForm("queryForm");
      this.handleQuery();
    },
    cancel() {
      this.open = false;
      this.reset();
    },
    reset() {
      this.form = {
        name: undefined,
        storeType: undefined,
        shapefilePath: undefined,
        host: undefined,
        port: undefined,
        database: undefined,
        user: undefined,
        password: undefined,
        geotiffPath: undefined,
        mosaicPath: undefined
      };
      this.resetForm("form");
    },
    handleAddDataStore() {
      this.reset();
      this.form.storeType = 'shapefile';
      this.open = true;
      this.title = "添加矢量数据存储";
    },
    handleAddCoverageStore() {
      this.reset();
      this.form.storeType = 'geotiff';
      this.open = true;
      this.title = "添加栅格数据存储";
    },
    submitForm() {
      this.$refs["form"].validate(valid => {
        if (valid) {
          const workspace = this.queryParams.workspace;
          if (this.form.storeType === 'shapefile') {
            createShapefileStore(workspace, this.form.name, this.form.shapefilePath).then(() => {
              this.$modal.msgSuccess("创建成功");
              this.open = false;
              this.getList();
            });
          } else if (this.form.storeType === 'postgis') {
            createPostGISStore(workspace, this.form.name, {
              host: this.form.host,
              port: this.form.port,
              database: this.form.database,
              user: this.form.user,
              password: this.form.password
            }).then(() => {
              this.$modal.msgSuccess("创建成功");
              this.open = false;
              this.getList();
            });
          } else if (this.form.storeType === 'geotiff') {
            createGeoTiffStore(workspace, this.form.name, this.form.geotiffPath).then(() => {
              this.$modal.msgSuccess("创建成功");
              this.open = false;
              this.getList();
            });
          } else {
            this.$modal.msgWarning("暂不支持此存储类型");
          }
        }
      });
    },
    handleView(row) {
      this.viewData = row;
      this.viewOpen = true;
    },
    handleDelete(row) {
      this.$modal.confirm('是否确认删除存储"' + row.name + '"？').then(() => {
        if (row.type === 'VECTOR') {
          return delDataStore(row.workspaceName, row.name);
        } else {
          return delCoverageStore(row.workspaceName, row.name);
        }
      }).then(() => {
        this.getList();
        this.$modal.msgSuccess("删除成功");
      }).catch(() => {});
    }
  }
};
</script>
