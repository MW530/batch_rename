package application.util;

import java.io.*;
import java.util.ArrayList;
import java.util.List;

import application.model.RenameData;

/**
 * 文件处理工具类
 */
public class FileUtils {
    
    /**
     * 从TXT文件中读取数据
     * @param file TXT文件
     * @return 文件中的行列表
     */
    public static List<String> readTxtFile(java.io.File file) {
        List<String> lines = new ArrayList<>();
        
        try (InputStreamReader read = new InputStreamReader(new FileInputStream(file), "UTF-8");
             BufferedReader br = new BufferedReader(read)) {
            
            String line;
            while ((line = br.readLine()) != null) {
                lines.add(line);
            }
        } catch (IOException e) {
            System.err.println("Error reading TXT file: " + file.getName());
            e.printStackTrace();
        }
        
        return lines;
    }
    
    /**
     * 获取文件扩展名（包含点号）
     * @param fileName 文件名
     * @return 扩展名
     */
    public static String getFileExtension(String fileName) {
        int lastDotIndex = fileName.lastIndexOf('.');
        if (lastDotIndex > -1) {
            return fileName.substring(lastDotIndex);
        }
        return ""; // 没有扩展名
    }
    
    /**
     * 检查文件是否为支持的Excel格式
     * @param fileName 文件名
     * @return 是否为Excel格式
     */
    public static boolean isExcelFile(String fileName) {
        String extension = getFileExtension(fileName).toLowerCase();
        return extension.equals(".xlsx") || extension.equals(".xls") || extension.equals(".csv");
    }
    
    /**
     * 检查文件是否为TXT格式
     * @param fileName 文件名
     * @return 是否为TXT格式
     */
    public static boolean isTxtFile(String fileName) {
        String extension = getFileExtension(fileName).toLowerCase();
        return extension.equals(".txt");
    }
}