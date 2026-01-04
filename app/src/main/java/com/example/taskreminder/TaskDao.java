package com.example.taskreminder;
import androidx.room.Update;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import java.util.List;

@Dao
public interface TaskDao {
    @Insert
    void insert(Task task);

    @Update
    void update(Task task);
    @Delete
    void delete(Task task);

    @Query("SELECT * FROM task_table ORDER BY timeInMillis ASC")
    List<Task> getAllTasks();
}