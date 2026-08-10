<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryForm" :inline="true" v-show="showSearch">
      <el-form-item label="样式名称" prop="name">
        <el-input
          v-model="queryParams.name"
          placeholder="请输入样式名称"
          clearable
          size="small"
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
          v-hasPermi="['gis:style:add']"
        >新增</el-button>
      </el-col>
      <right-toolbar @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="styleList">
      <el-table-column label="序号" type="index" width="50" align="center" />
      <el-table-column label="样式名称" prop="name" />
      <el-table-column label="工作空间" prop="workspaceName" width="120" />
      <el-table-column label="格式" prop="format" width="80" />
      <el-table-column label="操作" align="center" class-name="small-padding fixed-width" width="200">
        <template slot-scope="scope">
          <el-button
            size="mini"
            type="text"
            icon="el-icon-view"
            @click="handleViewSld(scope.row)"
          >查看SLD</el-button>
          <el-button
            size="mini"
            type="text"
            icon="el-icon-delete"
            @click="handleDelete(scope.row)"
            v-hasPermi="['gis:style:remove']"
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

    <el-dialog title="SLD样式内容" :visible.sync="sldOpen" width="60%" append-to-body>
      <el-input
        v-model="sldContent"
        type="textarea"
        :rows="20"
        readonly
      />
    </el-dialog>

    <el-dialog :title="title" :visible.sync="open" width="600px" append-to-body>
      <el-form ref="form" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="样式名称" prop="name">
          <el-input v-model="form.name" placeholder="请输入样式名称" />
        </el-form-item>
        <el-form-item label="SLD内容" prop="sldContent">
          <el-input v-model="form.sldContent" type="textarea" :rows="15" placeholder="请输入SLD样式内容" />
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
import { listStyle, getStyleSld, addStyle, delStyle } from "@/api/gis/style";

export default {
  name: "Style",
  data() {
    return {
      loading: true,
      showSearch: true,
      total: 0,
      styleList: [],
      title: "",
      open: false,
      sldOpen: false,
      sldContent: "",
      queryParams: {
        pageNum: 1,
        pageSize: 10,
        name: undefined
      },
      form: {},
      rules: {
        name: [
          { required: true, message: "样式名称不能为空", trigger: "blur" }
        ],
        sldContent: [
          { required: true, message: "SLD内容不能为空", trigger: "blur" }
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
      listStyle(this.queryParams).then(response => {
        this.styleList = response.rows;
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
        sldContent: undefined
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
      this.title = "添加样式";
    },
    handleViewSld(row) {
      getStyleSld(row.name).then(response => {
        this.sldContent = response.data || response.msg;
        this.sldOpen = true;
      });
    },
    submitForm() {
      this.$refs["form"].validate(valid => {
        if (valid) {
          addStyle(this.form).then(response => {
            this.$modal.msgSuccess("新增成功");
            this.open = false;
            this.getList();
          });
        }
      });
    },
    handleDelete(row) {
      this.$modal.confirm('是否确认删除样式"' + row.name + '"？').then(function() {
        return delStyle(row.name);
      }).then(() => {
        this.getList();
        this.$modal.msgSuccess("删除成功");
      }).catch(() => {});
    }
  }
};
</script>
