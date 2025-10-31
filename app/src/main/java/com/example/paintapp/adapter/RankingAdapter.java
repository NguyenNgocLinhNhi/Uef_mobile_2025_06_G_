package com.example.paintapp.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.paintapp.R;
import com.example.paintapp.data.model.UserRank;
import java.util.List;

public class RankingAdapter extends RecyclerView.Adapter<RankingAdapter.RankViewHolder> {

    private List<UserRank> userRankList;

    public RankingAdapter(List<UserRank> userRankList) {
        this.userRankList = userRankList;
    }

    @NonNull
    @Override
    public RankViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        // Sử dụng layout item_ranking_row
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_ranking_row, parent, false);
        return new RankViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull RankViewHolder holder, int position) {
        UserRank userRank = userRankList.get(position);
        holder.bind(userRank);
    }

    @Override
    public int getItemCount() {
        return userRankList != null ? userRankList.size() : 0;
    }

    public void updateList(List<UserRank> newList) {
        this.userRankList = newList;
        notifyDataSetChanged();
    }

    static class RankViewHolder extends RecyclerView.ViewHolder {
        TextView tvRankNumber, tvUserEmail, tvUserScore, tvUserTime;
        ImageView ivRankIcon; // Vẫn giữ tham chiếu nhưng không dùng

        public RankViewHolder(@NonNull View itemView) {
            super(itemView);
            tvRankNumber = itemView.findViewById(R.id.tvRankNumber);
            ivRankIcon = itemView.findViewById(R.id.ivRankIcon); // Icon này sẽ luôn ẩn
            tvUserEmail = itemView.findViewById(R.id.tvUserEmail);
            tvUserScore = itemView.findViewById(R.id.tvUserScore);
            tvUserTime = itemView.findViewById(R.id.tvUserTime);
        }

        void bind(UserRank userRank) {
            // Hiển thị dữ liệu cho hạng 4 trở đi
            tvRankNumber.setText(String.valueOf(userRank.rank));
            tvUserEmail.setText(userRank.email);
            tvUserScore.setText(String.valueOf(userRank.score));
            tvUserTime.setText(userRank.time);

            // Đảm bảo icon luôn ẩn và số hạng luôn hiện
            ivRankIcon.setVisibility(View.GONE);
            tvRankNumber.setVisibility(View.VISIBLE);
        }
    }
}