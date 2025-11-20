package application.model;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 存储重命名相关的数据模型
 */
public class RenameData {
    
    // 存储Excel数据，键是列索引，值是该列的所有数据（不包含表头）
    private Map<Integer, List<String>> excelColumnData;
    
    // 存储Excel表头，键是列索引，值是列名
    private Map<Integer, String> excelHeaderMap;
    
    // 存储从TXT文件读取的数据
    private List<String> txtData;
    
    // 当前选中的列数据
    private List<String> currentColumnData;
    
    public RenameData() {
        this.excelColumnData = new HashMap<>();
        this.excelHeaderMap = new HashMap<>();
        this.txtData = new ArrayList<>();
        this.currentColumnData = new ArrayList<>();
    }
    
    public Map<Integer, List<String>> getExcelColumnData() {
        return excelColumnData;
    }
    
    public void setExcelColumnData(Map<Integer, List<String>> excelColumnData) {
        this.excelColumnData = excelColumnData;
    }
    
    public Map<Integer, String> getExcelHeaderMap() {
        return excelHeaderMap;
    }
    
    public void setExcelHeaderMap(Map<Integer, String> excelHeaderMap) {
        this.excelHeaderMap = excelHeaderMap;
    }
    
    public List<String> getTxtData() {
        return txtData;
    }
    
    public void setTxtData(List<String> txtData) {
        this.txtData = txtData;
    }
    
    public List<String> getCurrentColumnData() {
        return currentColumnData;
    }
    
    public void setCurrentColumnData(List<String> currentColumnData) {
        this.currentColumnData = currentColumnData;
    }
    
    /**
     * 从Excel数据中获取指定列的数据
     * @param columnIndex 列索引
     * @return 该列的数据列表
     */
    public List<String> getColumnDataByIndex(Integer columnIndex) {
        return excelColumnData.getOrDefault(columnIndex, new ArrayList<>());
    }
    
    /**
     * 获取表头名称
     * @param columnIndex 列索引
     * @return 表头名称
     */
    public String getHeaderName(Integer columnIndex) {
        return excelHeaderMap.get(columnIndex);
    }
}