package com.example.paintapp.data.dao;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import com.example.paintapp.data.model.TaskDetailDone;

import java.util.List;

@Dao
public interface TaskDetailDoneDAO {

    @Insert
    void insert(TaskDetailDone d);

    // số lần user đã chơi task - Dùng EMAIL, vì session dùng EMAIL
    // ✅ Sửa tên bảng thành task_detail_done
    @Query("SELECT COUNT(*) FROM detail_done WHERE userEmail = :email AND taskAdminId = :taskAdminId")
    int getTimesPlayed(String email, int taskAdminId);

    // best score của user cho task
    // ✅ Sửa tên bảng thành task_detail_done
    @Query("SELECT MAX(score) FROM detail_done WHERE userEmail = :email AND taskAdminId = :taskId")
    Integer getBestScore(String email, int taskId);

    // best time của user (Lưu ý: timeUsed đang là String, MIN có thể không hoạt động đúng nếu format không chuẩn)
    // ✅ Sửa tên bảng thành task_detail_done
    // ⚠️ Cân nhắc đổi timeUsed thành kiểu long (miliseconds) để MIN hoạt động đáng tin cậy
    @Query("SELECT MIN(CAST(timeUsed AS INTEGER)) FROM detail_done WHERE userEmail = :email AND taskAdminId = :taskAdminId")
    Long getBestTime(String email, int taskAdminId); // Giả sử timeUsed có thể cast thành INTEGER (miliseconds)

    // Lịch sử chơi của user theo task
    // ✅ Sửa tên bảng thành task_detail_done
    @Query("SELECT * FROM detail_done WHERE userEmail = :email AND taskAdminId = :taskId ORDER BY timestamp DESC")
    List<TaskDetailDone> getHistory(String email, int taskId);

    // Ranking theo điểm cao nhất -> GROUP theo email
    // ✅ Sửa tên bảng thành task_detail_done
    @Query("SELECT userEmail FROM detail_done WHERE taskAdminId = :taskId GROUP BY userEmail ORDER BY MAX(score) DESC, MIN(CAST(timeUsed AS INTEGER)) ASC")
    List<String> getRanking(int taskId); // Thêm MIN timeUsed để départ nếu điểm bằng nhau

    // Giới hạn 3 lần chơi mỗi task
    // ✅ Sửa tên bảng thành task_detail_done
    @Query("SELECT COUNT(*) FROM detail_done WHERE userEmail = :email AND taskAdminId = :taskAdminId")
    int countPlayByUserAndTask(String email, int taskAdminId);

    // ✅ Sửa tên bảng thành task_detail_done
    @Query("SELECT COUNT(*) FROM detail_done WHERE timestamp >= :timestamp")
    int countCompletionsSince(long timestamp);

    // ✅ Sửa tên bảng thành task_detail_done
    @Query("SELECT * FROM detail_done WHERE userEmail = :userEmail AND taskAdminId = :taskAdminId LIMIT 1")
    TaskDetailDone getByUserAndTask(String userEmail, int taskAdminId);

    // Lấy bản ghi (lần chơi) có điểm số cụ thể, ưu tiên bản ghi có thời gian ngắn nhất
    // ✅ Sửa tên bảng thành task_detail_done
    @Query("SELECT * FROM detail_done WHERE userEmail = :email AND taskAdminId = :taskId AND score = :score ORDER BY CAST(timeUsed AS INTEGER) ASC LIMIT 1")
    TaskDetailDone getAttemptWithScore(String email, int taskId, int score);

    // ✅ Sửa tên bảng thành task_detail_done
    @Query("SELECT DISTINCT taskAdminId FROM detail_done WHERE userEmail = :email ORDER BY timestamp DESC")
    List<Integer> getCompletedTaskIdsForUser(String email);

    //  Lấy tất cả lịch sử của một user cụ thể
    // ✅ Sửa tên bảng thành task_detail_done
    @Query("SELECT * FROM detail_done WHERE userEmail = :userEmail ORDER BY timestamp DESC")
    List<TaskDetailDone> getAllHistoryForUser(String userEmail);

    // ✅ Sửa tên bảng thành task_admin (Giả sử bảng task admin tên là task_admin)
    @Query("SELECT name FROM tasks_admin WHERE id = :taskId LIMIT 1")
    String getTaskNameById(int taskId);

    // --- CÁC HÀM MỚI CHO BÁO CÁO ---

    // ✅ Lấy tất cả điểm của một user cho tất cả task
    @Query("SELECT score FROM detail_done WHERE userEmail = :userEmail")
    List<Integer> getAllScoresForUser(String userEmail);

    // ✅ Lấy tất cả điểm của một user cho một task cụ thể
    @Query("SELECT score FROM detail_done WHERE userEmail = :userEmail AND taskAdminId = :taskId")
    List<Integer> getAllScoresForUserAndTask(String userEmail, int taskId);

    // ✅ Lấy tất cả điểm cho một danh sách email và một task cụ thể
    @Query("SELECT score FROM detail_done WHERE userEmail IN (:userEmails) AND taskAdminId = :taskId")
    List<Integer> getScoresForUsersAndTask(List<String> userEmails, int taskId);

    // ✅ Lấy tất cả điểm cho một danh sách email (cho tất cả task)
    @Query("SELECT score FROM detail_done WHERE userEmail IN (:userEmails)")
    List<Integer> getAllScoresForUsers(List<String> userEmails);
    // ✅ Hàm mới: Đếm số lần hoàn thành của một task cụ thể (bởi tất cả user)
    @Query("SELECT COUNT(*) FROM detail_done WHERE taskAdminId = :taskId")
    int countCompletionsForTask(int taskId);

}