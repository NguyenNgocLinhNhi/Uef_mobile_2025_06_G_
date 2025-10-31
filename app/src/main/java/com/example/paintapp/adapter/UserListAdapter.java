package com.example.paintapp.adapter;

import android.annotation.SuppressLint;
import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.paintapp.R;
import com.example.paintapp.data.model.User;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class UserListAdapter extends RecyclerView.Adapter<UserListAdapter.UserViewHolder> {

    private final Context context;
    private List<User> userList;
    private OnUserClickListener listener;
    private String currentAdminEmail; // ✅ thêm để so sánh ẩn nút

    public interface OnUserClickListener {
        void onViewHistoryClick(User user);
    }

    public void setOnUserClickListener(OnUserClickListener listener) {
        this.listener = listener;
    }

    // ✅ Constructor mới có thêm email admin
    public UserListAdapter(Context context, List<User> userList, String currentAdminEmail) {
        this.context = context;
        this.userList = userList;
        this.currentAdminEmail = currentAdminEmail;
    }

    @NonNull
    @Override
    public UserViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_user, parent, false);
        return new UserViewHolder(view);
    }

    @SuppressLint("SetTextI18n")
    @Override
    public void onBindViewHolder(@NonNull UserViewHolder holder, int position) {
        User user = userList.get(position);

        holder.tvUserId.setText("ID: " + user.userId);
        holder.tvName.setText("Tên: " + (user.fullName != null && !user.fullName.isEmpty() ? user.fullName : "Chưa cập nhật"));
        holder.tvEmail.setText("Email: " + user.email);
        holder.tvGender.setText("Giới tính: " + (user.gender != null ? user.gender : "Chưa cập nhật"));

        SimpleDateFormat dobSdf = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
        String dobStr;
        if (user.dobTimestamp > 0) {
            try {
                dobStr = dobSdf.format(new Date(user.dobTimestamp));
            } catch (Exception e) {
                dobStr = "Lỗi định dạng";
            }
        } else {
            dobStr = "Chưa cập nhật";
        }
        holder.tvDob.setText("Ngày sinh: " + dobStr);

        SimpleDateFormat createdSdf = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault());
        String createdDate = createdSdf.format(new Date(user.createdAt));
        holder.tvCreatedAt.setText("Ngày đăng ký: " + createdDate);

        // ✅ Ẩn nút xem nếu là admin hiện tại
        if (user.email != null && user.email.equals(currentAdminEmail)) {
            holder.btnView.setVisibility(View.GONE);
        } else {
            holder.btnView.setVisibility(View.VISIBLE);
        }

        holder.btnView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onViewHistoryClick(user);
            }
        });
    }

    @Override
    public int getItemCount() {
        return userList != null ? userList.size() : 0;
    }

    @SuppressLint("NotifyDataSetChanged")
    public void updateList(List<User> filteredList) {
        this.userList = filteredList;
        notifyDataSetChanged();
    }

    public static class UserViewHolder extends RecyclerView.ViewHolder {
        TextView tvUserId, tvName, tvEmail, tvGender, tvDob, tvCreatedAt;
        Button btnView;

        public UserViewHolder(@NonNull View itemView) {
            super(itemView);
            tvUserId = itemView.findViewById(R.id.tvUserId);
            tvName = itemView.findViewById(R.id.tvUserName);
            tvEmail = itemView.findViewById(R.id.tvUserEmail);
            tvGender = itemView.findViewById(R.id.tvUserGender);
            tvDob = itemView.findViewById(R.id.tvUserDob);
            tvCreatedAt = itemView.findViewById(R.id.tvUserCreatedAt);
            btnView = itemView.findViewById(R.id.btnViewUser);
        }
    }
}
