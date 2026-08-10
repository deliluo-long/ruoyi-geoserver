<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryForm" :inline="true" v-show="showSearch">
      <el-form-item label="任务名称" prop="name">
        <el-input
          v-model="queryParams.name"
          placeholder="请输入任务名称"
          clearable
          size="small"
          @keyup.enter.native="handleQuery"
        />
      </el-form-item>
      <el-form-item label="分析类型" prop="type">
        <el-select v-model="queryParams.type" placeholder="请选择分析类型" clearable size="small">
          <el-option label="坡度分析" value="slope" />
          <el-option label="坡向分析" value="aspect" />
          <el-option label="裁剪分析" value="clip" />
          <el-option label="重采样" value="resample" />
          <el-option label="坐标转换" value="reprojection" />
        </el-select>
      </el-form-item>
      <el-form-item label="状态" prop="status">
        <el-select v-model="queryParams.status" placeholder="请选择状态" clearable size="small">
          <el-option label="待执行" value="PENDING" />
          <el-option label="执行中" value="RUNNING" />
          <el-option label="成功" value="SUCCESS" />
          <el-option label="失败" value="FAILED" />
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
          v-hasPermi="['gis:analysis:add']"
        >新增分析</el-button>
      </el-col>
      <right-toolbar @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="taskList">
      <el-table-column label="序号" type="index" width="50" align="center" />
      <el-table-column label="任务名称" prop="name" />
      <el-table-column label="分析类型" prop="type" width="100">
        <template slot-scope="scope">
          <el-tag :type="getTypeTag(scope.row.type)">
            {{ getTypeName(scope.row.type) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="输入图层" prop="inputLayer" :show-overflow-tooltip="true" />
      <el-table-column label="输出图层" prop="outputLayer" :show-overflow-tooltip="true" />
      <el-table-column label="状态" prop="status" width="80">
        <template slot-scope="scope">
          <el-tag :type="getStatusTag(scope.row.status)">
            {{ getStatusName(scope.row.status) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="创建时间" prop="createTime" width="160" />
      <el-table-column label="操作" align="center" class-name="small-padding fixed-width" width="200">
        <template slot-scope="scope">
          <el-button
            size="mini"
            type="text"
            icon="el-icon-video-play"
            @click="handleExecute(scope.row)"
            v-hasPermi="['gis:analysis:execute']"
            v-if="scope.row.status === 'PENDING'"
          >执行</el-button>
          <el-button
            size="mini"
            type="text"
            icon="el-icon-view"
            @click="handleView(scope.row)"
          >详情</el-button>
          <el-button
            size="mini"
            type="text"
            icon="el-icon-delete"
            @click="handleDelete(scope.row)"
            v-hasPermi="['gis:analysis:remove']"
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
      <el-form ref="form" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="任务名称" prop="name">
          <el-input v-model="form.name" placeholder="请输入任务名称" />
        </el-form-item>
        <el-form-item label="分析类型" prop="type">
          <el-select v-model="form.type" placeholder="请选择分析类型" style="width: 100%">
            <el-option label="坡度分析" value="slope" />
            <el-option label="坡向分析" value="aspect" />
            <el-option label="裁剪分析" value="clip" />
            <el-option label="重采样" value="resample" />
            <el-option label="坐标转换" value="reprojection" />
          </el-select>
        </el-form-item>
        <el-form-item label="输入图层" prop="inputLayer">
          <el-input v-model="form.inputLayer" placeholder="请输入输入图层名称" />
        </el-form-item>
        <el-form-item label="输出图层" prop="outputLayer">
          <el-input v-model="form.outputLayer" placeholder="请输入输出图层名称" />
        </el-form-item>
        <el-form-item label="参数配置" prop="params">
          <el-input v-model="form.params" type="textarea" :rows="4" placeholder="请输入JSON格式参数配置" />
        </el-form-item>
        <el-form-item label="描述" prop="description">
          <el-input v-model="form.description" type="textarea" placeholder="请输入描述" />
        </el-form-item>
      </el-form>
      <div slot="footer" class="dialog-footer">
        <el-button type="primary" @click="submitForm">确 定</el-button>
        <el-button @click="cancel">取 消</el-button>
      </div>
    </el-dialog>

    <el-dialog title="任务详情" :visible.sync="viewOpen" width="600px" append-to-body>
      <el-descriptions :column="2" border>
        <el-descriptions-item label="任务名称">{{ viewData.name }}</el-descriptions-item>
        <el-descriptions-item label="分析类型">{{ getTypeName(viewData.type) }}</el-descriptions-item>
        <el-descriptions-item label="输入图层" :span="2">{{ viewData.inputLayer }}</el-descriptions-item>
        <el-descriptions-item label="输出图层" :span="2">{{ viewData.outputLayer }}</el-descriptions-item>
        <el-descriptions-item label="状态">
          <el-tag :type="getStatusTag(viewData.status)">{{ getStatusName(viewData.status) }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="创建时间">{{ viewData.createTime }}</el-descriptions-item>
        <el-descriptions-item label="执行结果" :span="2">{{ viewData.result }}</el-descriptions-item>
      </el-descriptions>
    </el-dialog>
  </div>
</template>

<script>
import { listAnalysis, addAnalysis, executeAnalysis, delAnalysis } from "@/api/gis/analysis";

export default {
  name: "Analysis",
  data() {
    return {
      loading: true,
      showSearch: true,
      total: 0,
      taskList: [],
      title: "",
      open: false,
      viewOpen: false,
      viewData: {},
      queryParams: {
        pageNum: 1,
        pageSize: 10,
        name: undefined,
        type: undefined,
        status: undefined
      },
      form: {},
      rules: {
        name: [
          { required: true, message: "任务名称不能为空", trigger: "blur" }
        ],
        type: [
          { required: true, message: "分析类型不能为空", trigger: "change" }
        ],
        inputLayer: [
          { required: true, message: "输入图层不能为空", trigger: "blur" }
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
      listAnalysis(this.queryParams).then(response => {
        this.taskList = response.rows;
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
        type: undefined,
        inputLayer: undefined,
        outputLayer: undefined,
        params: undefined,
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
      this.title = "新增空间分析任务";
    },
    submitForm() {
      this.$refs["form"].validate(valid => {
        if (valid) {
          addAnalysis(this.form).then(response => {
            this.$modal.msgSuccess("新增成功");
            this.open = false;
            this.getList();
          });
        }
      });
    },
    handleExecute(row) {
      this.$modal.confirm('是否确认执行任务"' + row.name + '"？').then(function() {
        return executeAnalysis(row.id);
      }).then(() => {
        this.getList();
        this.$modal.msgSuccess("执行成功");
      }).catch(() => {});
    },
    handleView(row) {
      this.viewData = row;
      this.viewOpen = true;
    },
    handleDelete(row) {
      this.$modal.confirm('是否确认删除任务"' + row.name + '"？').then(function() {
        return delAnalysis(row.id);
      }).then(() => {
        this.getList();
        this.$modal.msgSuccess("删除成功");
      }).catch(() => {});
    },
    getTypeName(type) {
      const types = {
        slope: '坡度分析',
        aspect: '坡向分析',
        clip: '裁剪分析',
        resample: '重采样',
        reprojection: '坐标转换'
      };
      return types[type] || type;
    },
    getTypeTag(type) {
      const tags = {
        slope: 'primary',
        aspect: 'success',
        clip: 'warning',
        resample: 'info',
        reprojection: 'danger'
      };
      return tags[type] || '';
    },
    getStatusName(status) {
      const statuses = {
        PENDING: '待执行',
        RUNNING: '执行中',
        SUCCESS: '成功',
        FAILED: '失败'
      };
      return statuses[status] || status;
    },
    getStatusTag(status) {
      const tags = {
        PENDING: 'info',
        RUNNING: 'warning',
        SUCCESS: 'success',
        FAILED: 'danger'
      };
      return tags[status] || '';
    }
  }
};
</script>
