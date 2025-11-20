package application;

import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.ResourceBundle;

import application.exception.BatchRenameException;
import application.model.RenameData;
import application.service.RenameService;
import application.util.FileUtils;
import javafx.beans.value.ChangeListener;
import javafx.beans.value.ObservableValue;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.concurrent.Task;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.TextField;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Pane;
import javafx.scene.web.WebView;
import javafx.stage.Stage;

public class UIController implements Initializable {

    // 数据存储
    private RenameData renameData;
    private List<String> fileList; // 存储文件夹中的文件名
    private String targetFolderPath; // 目标文件夹路径
    private String workType = "重命名模式";
    
    // 用于撤销操作的映射
    private Map<String, String> originalToNewNameMap;
    
    // FXML组件
    @FXML
    private Pane root;
    @FXML
    private TextField chartTF;        // 表格/文本路径输入框
    @FXML
    private ChoiceBox<String> chartColCB;  // 表格列选择框
    @FXML
    private ListView<String> chartList;    // 表格数据显示列表
    @FXML
    private ProgressBar dataLoadProgress;  // 数据加载进度条
    
    @FXML
    private TextField FilePathTF;     // 文件夹路径输入框
    @FXML
    private ListView<String> FileListView; // 文件列表视图
    @FXML
    private WebView FilePreview;      // 文件预览
    @FXML
    private Label fileCountLabel;     // 文件数量标签
    @FXML
    private Button previewBtn;        // 切换预览按钮
    
    @FXML
    private ChoiceBox<String> TypeCB; // 工作模式选择框
    @FXML
    private TextField PrefexTF;       // 前缀/后缀输入框
    @FXML
    private Button submitB;          // 执行重命名按钮
    @FXML
    private Button previewRenameBtn; // 预览重命名按钮
    @FXML
    private Button undoRenameBtn;    // 撤销重命名按钮
    @FXML
    private Button refreshBtn;       // 刷新文件列表按钮
    @FXML
    private ProgressBar renameProgress; // 重命名进度条
    @FXML
    private Label progressLabel;     // 进度标签
    
    private Stage primaryStage;
    private boolean isPreviewVisible = true; // 控制预览是否可见
    
    @Override
    public void initialize(URL location, ResourceBundle resources) {
        initializeComponents();
        setupEventListeners();
        setupInitialStates();
    }
    
    /**
     * 初始化组件
     */
    private void initializeComponents() {
        this.renameData = new RenameData();
        this.fileList = new ArrayList<>();
        this.originalToNewNameMap = new HashMap<>();
        
        // 初始化工作模式选择框
        TypeCB.setItems(FXCollections.observableArrayList("重命名模式", "前缀模式", "后缀模式"));
        TypeCB.setValue("重命名模式");
        
        // 初始化文件数量标签
        fileCountLabel.setText("文件数量: 0");
        
        // 初始化进度条不可见
        renameProgress.setVisible(false);
        dataLoadProgress.setVisible(false);
        progressLabel.setText("准备就绪");
    }
    
    /**
     * 设置初始状态
     */
    private void setupInitialStates() {
        // 禁用撤销按钮，直到执行过重命名操作
        undoRenameBtn.setDisable(true);
    }
    
    /**
     * 设置事件监听器
     */
    private void setupEventListeners() {
        // 表格列选择变化监听器
        chartColCB.getSelectionModel().selectedItemProperty().addListener(new ChangeListener<String>() {
            @Override
            public void changed(ObservableValue<? extends String> observable, String oldValue, String newValue) {
                if (newValue != null) {
                    updateCurrentColumnData(newValue);
                }
            }
        });
        
        // 工作模式选择变化监听器
        TypeCB.getSelectionModel().selectedItemProperty().addListener(new ChangeListener<String>() {
            @Override
            public void changed(ObservableValue<? extends String> observable, String oldValue, String newValue) {
                workType = newValue;
            }
        });
    }
    
    /**
     * 选择表格或文本文件
     */
    @FXML
    protected void selectDataFile(MouseEvent event) {
        primaryStage = (Stage) root.getScene().getWindow();
        File selectedFile = Utils.chooseFile(primaryStage);
        
        if (selectedFile == null) {
            return; // 用户取消了选择
        }
        
        // 显示进度条
        dataLoadProgress.setVisible(true);
        dataLoadProgress.setProgress(0);
        progressLabel.setText("正在加载数据...");
        
        String fileName = selectedFile.getName();
        chartTF.setText(selectedFile.getPath());
        
        // 在后台线程中处理文件以避免界面冻结
        Task<Void> loadTask = new Task<Void>() {
            @Override
            protected Void call() throws Exception {
                if (FileUtils.isExcelFile(fileName)) {
                    // 处理Excel文件
                    handleExcelFile(selectedFile);
                } else if (FileUtils.isTxtFile(fileName)) {
                    // 处理TXT文件
                    handleTxtFile(selectedFile);
                } else {
                    throw new IllegalArgumentException("不支持的文件格式: " + fileName);
                }
                return null;
            }
            
            @Override
            protected void succeeded() {
                super.succeeded();
                dataLoadProgress.setVisible(false);
                progressLabel.setText("数据加载完成");
            }
            
            @Override
            protected void failed() {
                super.failed();
                dataLoadProgress.setVisible(false);
                progressLabel.setText("数据加载失败");
                Throwable ex = getException();
                if (ex != null) {
                    showAlert(AlertType.ERROR, "处理错误", "处理文件时发生错误: " + ex.getMessage());
                }
            }
        };
        
        new Thread(loadTask).start();
    }
    
    /**
     * 处理Excel文件
     */
    private void handleExcelFile(File excelFile) {
        try {
            Utils.parseExcel(excelFile);
            // 从UIController的静态变量获取数据
            java.util.Map<Integer, java.util.List<String>> parsedData = Utils.parseEasyData(UIController.nameData);
            renameData.setExcelColumnData(parsedData);
            renameData.setExcelHeaderMap(UIController.headMap);
            
            updateColumnChoiceBox();
            updateCurrentColumnData(UIController.headMap.get(0));
            
            System.out.println("Excel文件处理完成: " + excelFile.getName());
        } catch (Exception e) {
            System.err.println("处理Excel文件时出错: " + e.getMessage());
            e.printStackTrace();
            throw new RuntimeException(e);
        }
    }
    
    /**
     * 处理TXT文件
     */
    private void handleTxtFile(File txtFile) {
        try {
            List<String> txtData = FileUtils.readTxtFile(txtFile);
            renameData.setTxtData(txtData);
            
            // 使用TXT数据作为当前列数据
            renameData.setCurrentColumnData(txtData);
            
            // 更新列表视图
            updateListViewData(txtData);
            
            System.out.println("TXT文件处理完成: " + txtFile.getName());
        } catch (Exception e) {
            System.err.println("处理TXT文件时出错: " + e.getMessage());
            e.printStackTrace();
            throw new RuntimeException(e);
        }
    }
    
    /**
     * 更新列选择框
     */
    private void updateColumnChoiceBox() {
        ObservableList<String> columnNames = FXCollections.observableArrayList();
        java.util.Map<Integer, String> headerMap = renameData.getExcelHeaderMap();
        
        for (java.util.Map.Entry<Integer, String> entry : headerMap.entrySet()) {
            columnNames.add(entry.getValue());
        }
        
        chartColCB.setItems(columnNames);
        
        if (!headerMap.isEmpty()) {
            chartColCB.setValue(headerMap.get(0));
        }
    }
    
    /**
     * 更新当前列数据
     */
    private void updateCurrentColumnData(String columnName) {
        // 从表头映射中找到对应的列索引
        java.util.Map<Integer, String> headerMap = renameData.getExcelHeaderMap();
        Integer columnIndex = null;
        
        for (java.util.Map.Entry<Integer, String> entry : headerMap.entrySet()) {
            if (columnName.equals(entry.getValue())) {
                columnIndex = entry.getKey();
                break;
            }
        }
        
        if (columnIndex != null) {
            List<String> columnData = renameData.getColumnDataByIndex(columnIndex);
            renameData.setCurrentColumnData(columnData);
            updateListViewData(columnData);
        }
    }
    
    /**
     * 更新列表视图数据
     */
    private void updateListViewData(List<String> data) {
        ObservableList<String> observableData = FXCollections.observableArrayList(data);
        chartList.setItems(observableData);
    }
    
    /**
     * 选择目标文件夹
     */
    @FXML
    protected void selectTargetFolder(MouseEvent event) {
        primaryStage = (Stage) root.getScene().getWindow();
        String folderPath = Utils.folderPath(primaryStage);
        
        if (folderPath == null) {
            return; // 用户取消了选择
        }
        
        this.targetFolderPath = folderPath;
        FilePathTF.setText(folderPath);
        
        // 读取文件夹中的文件
        this.fileList = RenameService.readAllFileNames(folderPath);
        
        // 更新文件列表视图
        ObservableList<String> fileObservableList = FXCollections.observableArrayList(fileList);
        FileListView.setItems(fileObservableList);
        
        // 更新文件数量标签
        fileCountLabel.setText("文件数量: " + fileList.size());
        
        System.out.println("选择文件夹: " + folderPath);
    }
    
    /**
     * 刷新文件列表
     */
    @FXML
    protected void refreshFileList(ActionEvent event) {
        if (targetFolderPath == null || targetFolderPath.isEmpty()) {
            showAlert(AlertType.WARNING, "未选择文件夹", "请先选择要重命名的文件所在的文件夹");
            return;
        }
        
        // 重新读取文件夹中的文件
        this.fileList = RenameService.readAllFileNames(targetFolderPath);
        
        // 更新文件列表视图
        ObservableList<String> fileObservableList = FXCollections.observableArrayList(fileList);
        FileListView.setItems(fileObservableList);
        
        // 更新文件数量标签
        fileCountLabel.setText("文件数量: " + fileList.size());
        
        System.out.println("刷新文件列表，当前文件数量: " + fileList.size());
    }
    
    /**
     * 预览重命名结果
     */
    @FXML
    protected void previewRename(ActionEvent event) {
        if (targetFolderPath == null || targetFolderPath.isEmpty()) {
            showAlert(AlertType.WARNING, "未选择文件夹", "请先选择要重命名的文件所在的文件夹");
            return;
        }
        
        if (renameData.getCurrentColumnData().isEmpty()) {
            showAlert(AlertType.WARNING, "无数据", "请先选择包含新文件名的表格或文本文件");
            return;
        }
        
        if (fileList.isEmpty()) {
            showAlert(AlertType.WARNING, "无文件", "目标文件夹中没有文件");
            return;
        }
        
        try {
            // 根据工作模式生成新的文件名
            List<String> newNames = generateNewNames();
            
            // 创建预览字符串
            StringBuilder previewText = new StringBuilder("重命名预览:\n\n");
            int count = Math.min(fileList.size(), newNames.size());
            for (int i = 0; i < count; i++) {
                previewText.append(String.format("%s  →  %s\n", fileList.get(i), newNames.get(i)));
            }
            
            // 显示预览对话框
            Alert previewAlert = new Alert(AlertType.INFORMATION);
            previewAlert.setTitle("重命名预览");
            previewAlert.setHeaderText("即将执行的重命名操作");
            previewAlert.setContentText(previewText.toString());
            previewAlert.getDialogPane().setPrefWidth(600);
            previewAlert.showAndWait();
            
        } catch (Exception e) {
            System.err.println("预览重命名时发生错误: " + e.getMessage());
            e.printStackTrace();
            showAlert(AlertType.ERROR, "预览错误", "预览重命名时发生错误: " + e.getMessage());
        }
    }
    
    /**
     * 执行重命名操作
     */
    @FXML
    protected void performRename(ActionEvent event) {
        if (targetFolderPath == null || targetFolderPath.isEmpty()) {
            showAlert(AlertType.WARNING, "未选择文件夹", "请先选择要重命名的文件所在的文件夹");
            return;
        }
        
        if (renameData.getCurrentColumnData().isEmpty()) {
            showAlert(AlertType.WARNING, "无数据", "请先选择包含新文件名的表格或文本文件");
            return;
        }
        
        if (fileList.isEmpty()) {
            showAlert(AlertType.WARNING, "无文件", "目标文件夹中没有文件");
            return;
        }
        
        // 显示确认对话框
        Alert confirmAlert = new Alert(AlertType.CONFIRMATION);
        confirmAlert.setTitle("确认重命名");
        confirmAlert.setHeaderText("确认执行重命名操作");
        confirmAlert.setContentText("您确定要执行重命名操作吗？此操作不可逆。");
        
        if (confirmAlert.showAndWait().get() != javafx.scene.control.ButtonType.OK) {
            return; // 用户取消了操作
        }
        
        // 启动后台任务执行重命名
        Task<Void> renameTask = new Task<Void>() {
            @Override
            protected Void call() throws Exception {
                // 准备重命名的文件列表
                List<File> filesToRename = new ArrayList<>();
                for (String fileName : fileList) {
                    File file = new File(targetFolderPath + File.separator + fileName);
                    if (file.exists()) {
                        filesToRename.add(file);
                    }
                }
                
                // 根据工作模式准备新的文件名
                List<String> newNames = generateNewNames();
                
                // 执行重命名并记录原始和新名称的映射
                originalToNewNameMap = RenameService.batchRenameWithMapping(filesToRename, newNames);
                
                return null;
            }
            
            @Override
            protected void succeeded() {
                super.succeeded();
                renameProgress.setVisible(false);
                progressLabel.setText("重命名完成！");
                undoRenameBtn.setDisable(false); // 启用撤销按钮
                showAlert(AlertType.INFORMATION, "成功", "文件重命名操作完成！");
                refreshFileList(null); // 刷新文件列表
            }
            
            @Override
            protected void failed() {
                super.failed();
                renameProgress.setVisible(false);
                progressLabel.setText("重命名失败");
                Throwable ex = getException();
                if (ex != null) {
                    if (ex instanceof BatchRenameException) {
                        showAlert(AlertType.ERROR, "重命名失败", "重命名过程中发生错误: " + ex.getMessage());
                    } else {
                        showAlert(AlertType.ERROR, "错误", "执行重命名时发生未知错误: " + ex.getMessage());
                    }
                }
            }
            
            @Override
            protected void updateProgress(double workDone, double max) {
                super.updateProgress(workDone, max);
                renameProgress.setProgress(workDone / max);
            }
        };
        
        // 显示进度条
        renameProgress.setVisible(true);
        progressLabel.setText("正在重命名...");
        
        new Thread(renameTask).start();
    }
    
    /**
     * 撤销重命名操作
     */
    @FXML
    protected void undoRename(ActionEvent event) {
        if (originalToNewNameMap.isEmpty()) {
            showAlert(AlertType.WARNING, "无操作可撤销", "没有可以撤销的重命名操作");
            return;
        }
        
        // 显示确认对话框
        Alert confirmAlert = new Alert(AlertType.CONFIRMATION);
        confirmAlert.setTitle("确认撤销");
        confirmAlert.setHeaderText("确认撤销重命名操作");
        confirmAlert.setContentText("您确定要撤销重命名操作吗？");
        
        if (confirmAlert.showAndWait().get() != javafx.scene.control.ButtonType.OK) {
            return; // 用户取消了操作
        }
        
        try {
            // 执行撤销操作
            int count = RenameService.undoRename(originalToNewNameMap, targetFolderPath);
            
            // 清空映射
            originalToNewNameMap.clear();
            
            // 禁用撤销按钮
            undoRenameBtn.setDisable(true);
            
            // 刷新文件列表
            refreshFileList(null);
            
            showAlert(AlertType.INFORMATION, "撤销成功", String.format("成功撤销了 %d 个文件的重命名操作", count));
            
        } catch (IOException e) {
            System.err.println("撤销重命名时发生错误: " + e.getMessage());
            e.printStackTrace();
            showAlert(AlertType.ERROR, "撤销失败", "撤销重命名时发生错误: " + e.getMessage());
        }
    }
    
    /**
     * 切换预览显示
     */
    @FXML
    protected void togglePreview(MouseEvent event) {
        isPreviewVisible = !isPreviewVisible;
        FilePreview.setVisible(isPreviewVisible);
        previewBtn.setText(isPreviewVisible ? "隐藏预览" : "显示预览");
    }
    
    /**
     * 根据工作模式生成新文件名
     */
    private List<String> generateNewNames() {
        List<String> newNames = new ArrayList<>();
        List<String> currentColumnData = renameData.getCurrentColumnData();
        
        switch (workType) {
            case "重命名模式":
                newNames.addAll(currentColumnData);
                break;
                
            case "前缀模式":
                String prefix = PrefexTF.getText().trim();
                for (int i = 0; i < Math.min(fileList.size(), currentColumnData.size()); i++) {
                    String newName = currentColumnData.get(i) + prefix + getFileBaseName(fileList.get(i));
                    newNames.add(newName);
                }
                break;
                
            case "后缀模式":
                String suffix = PrefexTF.getText().trim();
                for (int i = 0; i < Math.min(fileList.size(), currentColumnData.size()); i++) {
                    String newName = getFileBaseName(fileList.get(i)) + suffix + currentColumnData.get(i);
                    newNames.add(newName);
                }
                break;
                
            default:
                newNames.addAll(currentColumnData);
                break;
        }
        
        // 检查是否有重复的文件名
        List<String> uniqueNames = new ArrayList<>();
        for (int i = 0; i < newNames.size(); i++) {
            String name = newNames.get(i);
            String uniqueName = ensureUniqueFileName(name, uniqueNames);
            uniqueNames.add(uniqueName);
        }
        
        return uniqueNames;
    }
    
    /**
     * 确保文件名唯一
     */
    private String ensureUniqueFileName(String fileName, List<String> existingNames) {
        if (!existingNames.contains(fileName)) {
            return fileName;
        }
        
        String baseName = getFileBaseName(fileName);
        String extension = getFileExtension(fileName);
        int counter = 1;
        
        String uniqueName;
        do {
            uniqueName = baseName + "(" + counter + ")" + extension;
            counter++;
        } while (existingNames.contains(uniqueName));
        
        return uniqueName;
    }
    
    /**
     * 获取文件扩展名
     */
    private String getFileExtension(String fileName) {
        int lastDotIndex = fileName.lastIndexOf('.');
        if (lastDotIndex > 0) {
            return fileName.substring(lastDotIndex);
        }
        return "";
    }
    
    /**
     * 获取文件名（不包含扩展名）
     */
    private String getFileBaseName(String fileName) {
        int lastDotIndex = fileName.lastIndexOf('.');
        if (lastDotIndex > 0) {
            return fileName.substring(0, lastDotIndex);
        }
        return fileName;
    }
    
    /**
     * 显示提示对话框
     */
    private void showAlert(AlertType type, String title, String message) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
    
    // 保持与原始代码的兼容性
    public static java.util.List<java.util.Map<Integer, String>> nameData;
    public static java.util.Map<Integer, String> headMap;
}