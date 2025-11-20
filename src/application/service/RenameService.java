package application.service;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import application.exception.BatchRenameException;

public class RenameService {
    
    /**
     * 批量重命名文件
     * @param files 要重命名的文件列表
     * @param newNames 新文件名列表
     * @throws BatchRenameException 当文件数量与名称数量不匹配或重命名失败时抛出
     */
    public static void batchRename(List<File> files, List<String> newNames) throws BatchRenameException {
        if (files.size() != newNames.size()) {
            int minSize = Math.min(files.size(), newNames.size());
            for (int i = 0; i < minSize; i++) {
                if (!renameFile(files.get(i), newNames.get(i))) {
                    throw new BatchRenameException("Failed to rename file: " + files.get(i).getName());
                }
            }
            System.out.println("Warning: Number of files and names do not match. Only processed " + minSize + " files.");
        } else {
            for (int i = 0; i < files.size(); i++) {
                if (!renameFile(files.get(i), newNames.get(i))) {
                    throw new BatchRenameException("Failed to rename file: " + files.get(i).getName());
                }
            }
        }
    }
    
    /**
     * 批量重命名文件并返回原始文件名与新文件名的映射
     * @param files 要重命名的文件列表
     * @param newNames 新文件名列表
     * @return 原始文件名与新文件名的映射
     * @throws BatchRenameException 当文件数量与名称数量不匹配或重命名失败时抛出
     */
    public static Map<String, String> batchRenameWithMapping(List<File> files, List<String> newNames) throws BatchRenameException {
        Map<String, String> nameMapping = new HashMap<>();
        
        if (files.size() != newNames.size()) {
            int minSize = Math.min(files.size(), newNames.size());
            for (int i = 0; i < minSize; i++) {
                File originalFile = files.get(i);
                String newName = newNames.get(i);
                
                if (renameFile(originalFile, newName)) {
                    nameMapping.put(originalFile.getName(), newName + getFileExtension(originalFile.getPath()));
                } else {
                    throw new BatchRenameException("Failed to rename file: " + originalFile.getName());
                }
            }
            System.out.println("Warning: Number of files and names do not match. Only processed " + minSize + " files.");
        } else {
            for (int i = 0; i < files.size(); i++) {
                File originalFile = files.get(i);
                String newName = newNames.get(i);
                
                if (renameFile(originalFile, newName)) {
                    nameMapping.put(originalFile.getName(), newName + getFileExtension(originalFile.getPath()));
                } else {
                    throw new BatchRenameException("Failed to rename file: " + originalFile.getName());
                }
            }
        }
        
        return nameMapping;
    }
    
    /**
     * 撤销重命名操作
     * @param nameMapping 原始文件名与新文件名的映射
     * @param folderPath 目标文件夹路径
     * @return 成功撤销的文件数量
     * @throws IOException 当撤销操作失败时抛出
     */
    public static int undoRename(Map<String, String> nameMapping, String folderPath) throws IOException {
        int successCount = 0;
        
        for (Map.Entry<String, String> entry : nameMapping.entrySet()) {
            String originalName = entry.getKey(); // 原始文件名
            String newName = entry.getValue();    // 当前文件名（重命名后的）
            
            File currentFile = new File(folderPath + File.separator + newName);
            File originalFile = new File(folderPath + File.separator + originalName);
            
            // 检查当前文件是否存在
            if (!currentFile.exists()) {
                System.err.println("File does not exist, cannot undo: " + currentFile.getPath());
                continue;
            }
            
            // 检查原始文件名是否已存在
            if (originalFile.exists()) {
                System.err.println("Original file already exists, cannot undo: " + originalFile.getPath());
                continue;
            }
            
            // 执行撤销操作（将当前文件名改回原始文件名）
            boolean success = currentFile.renameTo(originalFile);
            if (success) {
                System.out.println("Successfully undid rename: " + currentFile.getName() + " -> " + originalFile.getName());
                successCount++;
            } else {
                System.err.println("Failed to undo rename: " + currentFile.getName() + " -> " + originalFile.getName());
                throw new IOException("Failed to undo rename: " + currentFile.getName());
            }
        }
        
        return successCount;
    }
    
    /**
     * 重命名单个文件
     * @param file 要重命名的文件
     * @param newName 新文件名（不包含扩展名）
     * @return 重命名是否成功
     */
    public static boolean renameFile(File file, String newName) {
        if (newName == null || newName.trim().isEmpty()) {
            System.err.println("Invalid new name for file: " + file.getName());
            return false;
        }
        
        try {
            String directoryPath = getFileDirectoryPath(file.getPath());
            String fileExtension = getFileExtension(file.getPath());
            String newFileName = directoryPath + File.separator + newName + fileExtension;
            File newFile = new File(newFileName);
            
            // 检查目标文件是否已存在
            if (newFile.exists()) {
                System.err.println("File already exists: " + newFile.getName());
                return false;
            }
            
            boolean success = file.renameTo(newFile);
            if (success) {
                System.out.println("Successfully renamed: " + file.getName() + " -> " + newFile.getName());
            } else {
                System.err.println("Failed to rename: " + file.getName() + " -> " + newFileName);
            }
            return success;
        } catch (Exception e) {
            System.err.println("Exception occurred while renaming file: " + file.getName());
            e.printStackTrace();
            return false;
        }
    }
    
    /**
     * 获取文件路径中的目录部分
     * @param completePath 完整文件路径
     * @return 目录路径
     */
    public static String getFileDirectoryPath(String completePath) {
        int lastSeparatorIndex = Math.max(completePath.lastIndexOf('/'), completePath.lastIndexOf('\\'));
        if (lastSeparatorIndex == -1) {
            return completePath; // 如果没有找到分隔符，返回原始路径
        }
        return completePath.substring(0, lastSeparatorIndex);
    }
    
    /**
     * 获取文件扩展名（包含点号）
     * @param completePath 完整文件路径
     * @return 文件扩展名
     */
    public static String getFileExtension(String completePath) {
        int lastDotIndex = completePath.lastIndexOf('.');
        if (lastDotIndex > -1 && lastDotIndex > completePath.lastIndexOf(File.separator)) {
            return completePath.substring(lastDotIndex);
        }
        return ""; // 没有扩展名
    }
    
    /**
     * 读取文件夹中的所有文件名
     * @param folderPath 文件夹路径
     * @return 文件名列表
     */
    public static List<String> readAllFileNames(String folderPath) {
        List<String> fileNames = new ArrayList<>();
        File folder = new File(folderPath);
        
        if (folder.exists() && folder.isDirectory()) {
            File[] files = folder.listFiles();
            if (files != null) {
                for (File file : files) {
                    if (file.isFile()) {
                        fileNames.add(file.getName());
                    }
                }
            }
        }
        
        return fileNames;
    }
}