package com.example.paintapp.data.model;

public class UserRank {
    public int rank;
    public String email;
    public int score;
    public String time; // Lưu dưới dạng "mm:ss"

    public UserRank(int rank, String email, int score, String time) {
        this.rank = rank;
        this.email = email;
        this.score = score;
        this.time = time;
    }
}