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
          />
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
          @click="handleAdd"
          v-hasPermi="['gis:layergroup:add']"
        >新增图层组</el-button>
      </el-col>
      <right-toolbar @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="layerGroupList">
      <el-table-column label="序号" type="index" width="50" align="center" />
      <el-table-column label="图层组名称" prop="name" />
      <el-table-column label="工作空间" prop="workspaceName" width="120" />
      <el-table-column label="标题" prop="title" :show-overflow-tooltip="true" />
      <el-table-column label="模式" prop="mode" width="80" align="center" />
      <el-table-column label="边界范围" prop="bounds" width="280" :show-overflow-tooltip="true">
        <template slot-scope="scope">
          <span v-if="scope.row.bounds" style="font-size: 12px; color: var(--ef-ink-2);">
            <i class="el-icon-aim" style="margin-right: 3px;"></i>{{ scope.row.bounds }}
          </span>
          <span v-else>-</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" align="center" class-name="small-padding fixed-width" width="150">
        <template slot-scope="scope">
          <el-button
            size="mini"
            type="text"
            icon="el-icon-view"
            @click="handleView(scope.row)"
          >查看</el-button>
          <el-button
            size="mini"
            type="text"
            icon="el-icon-delete"
            @click="handleDelete(scope.row)"
            v-hasPermi="['gis:layergroup:remove']"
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

    <el-dialog title="图层组详情" :visible.sync="viewOpen" width="600px" append-to-body>
      <el-descriptions :column="2" border>
        <el-descriptions-item label="名称">{{ viewData.name }}</el-descriptions-item>
        <el-descriptions-item label="工作空间">{{ viewData.workspaceName }}</el-descriptions-item>
        <el-descriptions-item label="标题" :span="2">{{ viewData.title }}</el-descriptions-item>
        <el-descriptions-item label="模式">{{ viewData.mode }}</el-descriptions-item>
        <el-descriptions-item label="边界">{{ viewData.bounds }}</el-descriptions-item>
      </el-descriptions>
    </el-dialog>

    <el-dialog :title="title" :visible.sync="open" width="600px" append-to-body>
      <el-form ref="form" :model="form" :rules="rules" label-width="120px">
        <el-form-item label="图层组名称" prop="name">
          <el-input v-model="form.name" placeholder="请输入图层组名称" />
        </el-form-item>
        <el-form-item label="标题" prop="title">
          <el-input v-model="form.title" placeholder="请输入标题" />
        </el-form-item>
        <el-form-item label="包含图层" prop="layerNames">
          <el-select v-model="form.layerNames" multiple placeholder="请选择图层" style="width: 100%">
            <el-option
              v-for="layer in layerList"
              :key="layer.name"
              :label="layer.name"
              :value="layer.name"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="边界范围(可选)" prop="bounds">
          <el-input v-model="form.bounds" placeholder="格式: minx,miny,maxx,maxy" />
        </el-form-item>
      </el-form>
      <div slot="footer" class="dialog-footer">
        <el-button type="primary" @click="submitForm">确 定</el-button>
        <el-button @click="cancel">取 消</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import { listLayerGroup, delLayerGroup, addLayerGroup } from "@/api/gis/layergroup";
import { listWorkspace } from "@/api/gis/workspace";
import { listLayer } from "@/api/gis/layer";

export default {
  name: "LayerGroup",
  data() {
    return {
      loading: true,
      showSearch: true,
      total: 0,
      layerGroupList: [],
      workspaceList: [],
      layerList: [],
      viewOpen: false,
      viewData: {},
      title: "",
      open: false,
      form: {},
      rules: {
        name: [
          { required: true, message: "图层组名称不能为空", trigger: "blur" }
        ],
        layerNames: [
          { required: true, message: "请至少选择一个图层", trigger: "change" }
        ]
      },
      queryParams: {
        pageNum: 1,
        pageSize: 10,
        workspace: undefined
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
      listLayerGroup(this.queryParams.workspace).then(response => {
        this.layerGroupList = response.rows;
        this.total = response.total;
        this.loading = false;
      });
    },
    getLayerList() {
      if (this.queryParams.workspace) {
        listLayer({ workspace: this.queryParams.workspace }).then(response => {
          this.layerList = response.rows || [];
        });
      }
    },
    handleQuery() {
      this.queryParams.pageNum = 1;
      this.getList();
    },
    resetQuery() {
      this.resetForm("queryForm");
      this.handleQuery();
    },
    handleAdd() {
      this.reset();
      this.getLayerList();
      this.open = true;
      this.title = "添加图层组";
    },
    reset() {
      this.form = {
        name: undefined,
        title: undefined,
        layerNames: [],
        bounds: undefined
      };
      this.resetForm("form");
    },
    cancel() {
      this.open = false;
      this.reset();
    },
    submitForm() {
      this.$refs["form"].validate(valid => {
        if (valid) {
          addLayerGroup(this.queryParams.workspace, this.form).then(() => {
            this.$modal.msgSuccess("创建成功");
            this.open = false;
            this.getList();
          });
        }
      });
    },
    handleView(row) {
      this.viewData = row;
      this.viewOpen = true;
    },
    handleDelete(row) {
      this.$modal.confirm('是否确认删除图层组"' + row.name + '"？').then(function() {
        return delLayerGroup(row.workspaceName, row.name);
      }).then(() => {
        this.getList();
        this.$modal.msgSuccess("删除成功");
      }).catch(() => {});
    }
  }
};
</script>
