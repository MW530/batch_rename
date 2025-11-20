package application;

import java.io.File;
import java.util.List;
import java.util.Map;

import javafx.stage.DirectoryChooser;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import com.alibaba.excel.EasyExcel;

public class Utils {
    
    /**
     * 选择文件夹路径
     */
    public static String folderPath(Stage stage) {
        DirectoryChooser directoryChooser = new DirectoryChooser();
        File file = directoryChooser.showDialog(stage);
        if (file != null) {
            return file.getPath();
        }
        return null; // 用户取消了选择
    }
    
    /**
     * 选择文件
     */
    public static File chooseFile(Stage stage) {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Open [name] File");
        fileChooser.getExtensionFilters().addAll(
            new FileChooser.ExtensionFilter("EXCEL", "*.xlsx", "*.xls", "*.csv"),
            new FileChooser.ExtensionFilter("文本", "*.txt")
        );
        return fileChooser.showOpenDialog(stage);
    }
    
    /**
     * 解析Excel文件
     */
    public static void parseExcel(File file) {
        // ExcelRead自动读取UIController中的nameData并注入
        EasyExcel.read(file, new ExcelRead()).sheet().doRead();
    }
    
    /**
     * 将EasyExcel解析的数据转换为新的数据结构
     */
    public static Map<Integer, java.util.List<String>> parseEasyData(List<Map<Integer, String>> data) {
        Map<Integer, java.util.List<String>> newDataMap = new java.util.HashMap<Integer, java.util.List<String>>();
        Map<Integer, String> headMap = UIController.headMap;
        
        for (Map.Entry<Integer, String> entry : headMap.entrySet()) {
            java.util.List<String> nameArray = new java.util.ArrayList<String>();
            Integer key = entry.getKey();
            newDataMap.put(key, nameArray);
        }
        
        for (int i = 0; i < data.size(); i++) {
            Map<Integer, String> item = data.get(i);
            for (Map.Entry<Integer, String> entry : data.get(i).entrySet()) {
                Integer mapKey = entry.getKey();
                String mapValue = entry.getValue();
                newDataMap.get(mapKey).add(mapValue);
            }
        }
        
        return newDataMap;
    }
}