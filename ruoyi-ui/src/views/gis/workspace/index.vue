<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryForm" :inline="true" v-show="showSearch">
      <el-form-item label="工作空间名称" prop="name">
        <el-input
          v-model="queryParams.name"
          placeholder="请输入工作空间名称"
          clearable
          size="small"
          prefix-icon="el-icon-search"
          @keyup.enter.native="handleQuery"
        />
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
          v-hasPermi="['gis:workspace:add']"
        >新增工作空间</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="info"
          plain
          icon="el-icon-cpu"
          size="mini"
          @click="handleAiSummary"
        >AI 总结</el-button>
      </el-col>
      <right-toolbar @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="workspaceList" border stripe>
      <el-table-column label="序号" type="index" width="60" align="center">
        <template slot-scope="scope">
          <i class="el-icon-folder-opened" style="color: #409EFF; margin-right: 5px;"></i>
          {{ scope.$index + 1 }}
        </template>
      </el-table-column>
      <el-table-column label="工作空间名称" prop="name">
        <template slot-scope="scope">
          <el-link type="primary" icon="el-icon-s-platform">
            <span style="margin-left: 5px;">{{ scope.row.name }}</span>
          </el-link>
        </template>
      </el-table-column>
      <el-table-column label="命名空间URI" prop="uri" :show-overflow-tooltip="true">
        <template slot-scope="scope">
          <i class="el-icon-link" style="color: #67C23A; margin-right: 5px;"></i>
          {{ scope.row.uri || '-' }}
        </template>
      </el-table-column>
      <el-table-column label="操作" align="center" class-name="small-padding fixed-width" width="200">
        <template slot-scope="scope">
          <el-button
            size="mini"
            type="text"
            icon="el-icon-view"
            @click="handleViewLayers(scope.row)"
            style="color: #409EFF;"
          >查看图层</el-button>
          <el-button
            size="mini"
            type="text"
            icon="el-icon-delete"
            @click="handleDelete(scope.row)"
            v-hasPermi="['gis:workspace:remove']"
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

    <el-dialog :title="title" :visible.sync="open" width="500px" append-to-body>
      <el-form ref="form" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="工作空间名称" prop="name">
          <el-input v-model="form.name" placeholder="请输入工作空间名称" prefix-icon="el-icon-folder">
            <template slot="prepend">ws_</template>
          </el-input>
        </el-form-item>
        <el-form-item label="命名空间URI" prop="uri">
          <el-input v-model="form.uri" placeholder="请输入命名空间URI，如 http://example.com">
            <template slot="prepend">http://</template>
          </el-input>
        </el-form-item>
        <el-form-item label="描述" prop="description">
          <el-input v-model="form.description" type="textarea" :rows="3" placeholder="请输入描述" />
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
import { listWorkspace, addWorkspace, delWorkspace } from "@/api/gis/workspace";

export default {
  name: "Workspace",
  data() {
    return {
      loading: true,
      showSearch: true,
      total: 0,
      workspaceList: [],
      title: "",
      open: false,
      queryParams: {
        pageNum: 1,
        pageSize: 10,
        name: undefined
      },
      form: {},
      rules: {
        name: [
          { required: true, message: "工作空间名称不能为空", trigger: "blur" },
          { min: 2, max: 50, message: "长度在 2 到 50 个字符", trigger: "blur" }
        ]
      }
    };
  },
  created() {
    this.getList();
  },
  methods: {
    getList() {
      this.loading = true;
      listWorkspace(this.queryParams).then(response => {
        this.workspaceList = response.rows;
        this.total = response.total;
        this.loading = false;
      });
    },
    cancel() {
      this.open = false;
      this.reset();
    },
    reset() {
      this.form = {
        name: undefined,
        uri: undefined,
        description: undefined
      };
      this.resetForm("form");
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
      this.open = true;
      this.title = "添加工作空间";
    },
    // 场景化 AI 入口：让 AI 总结所有工作空间与图层资产现状
    handleAiSummary() {
      const question = "请总结平台当前的 GIS 资产现状：列出所有工作空间及各自包含的图层数量和图层清单，" +
        "并对整体数据组织给出优化建议（如工作空间划分是否合理、命名规范等）。";
      if (this.$aiAssistant) {
        this.$aiAssistant.open(question);
      } else {
        this.$message.warning("AI 助手组件未加载");
      }
    },
    handleViewLayers(row) {
      this.$router.push({ path: '/gis/layer', query: { workspace: row.name } });
    },
    submitForm() {
      this.$refs["form"].validate(valid => {
        if (valid) {
          existsWorkspace(this.form.name).then(res => {
            if (res.data) {
              this.$modal.msgError("工作空间已存在: " + this.form.name);
              return;
            }
            addWorkspace(this.form).then(response => {
              this.$modal.msgSuccess("新增成功");
              this.open = false;
              this.getList();
            });
          });
        }
      });
    },
    handleDelete(row) {
      this.$modal.confirm('是否确认删除工作空间"' + row.name + '"？删除后不可恢复！').then(function() {
        return delWorkspace(row.name);
      }).then(() => {
        this.getList();
        this.$modal.msgSuccess("删除成功");
      }).catch(() => {});
    }
  }
};
</script>

<style scoped>
.el-table {
  margin-top: 15px;
}
</style>
