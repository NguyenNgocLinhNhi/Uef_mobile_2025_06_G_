package com.example.paintapp.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import com.example.paintapp.R;
import com.example.paintapp.data.model.Shape;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class ShapeAdapter extends RecyclerView.Adapter<ShapeAdapter.ShapeViewHolder> {

    private List<Shape> shapeList = new ArrayList<>();
    private final OnItemClickListener listener;

    public interface OnItemClickListener {
        void onEditClick(Shape shape);
        void onDeleteClick(Shape shape);
    }

    public ShapeAdapter(OnItemClickListener listener) {
        this.listener = listener;
    }

    @NonNull
    @Override
    public ShapeViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_admin_shape, parent, false);
        return new ShapeViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ShapeViewHolder holder, int position) {
        Shape currentShape = shapeList.get(position);
        holder.bind(currentShape, listener);
    }

    @Override
    public int getItemCount() {
        return shapeList.size();
    }

    public void updateList(List<Shape> newList) {
        this.shapeList.clear();
        if (newList != null) {
            this.shapeList.addAll(newList);
        }
        notifyDataSetChanged();
    }

    static class ShapeViewHolder extends RecyclerView.ViewHolder {
        TextView tvShapeId, tvShapeName, tvShapeCategory;
        ImageView imgShape;
        Button btnEdit, btnDelete;

        public ShapeViewHolder(@NonNull View itemView) {
            super(itemView);
            imgShape = itemView.findViewById(R.id.imgShape);
            tvShapeId = itemView.findViewById(R.id.tvShapeId);
            tvShapeName = itemView.findViewById(R.id.tvShapeName);
            tvShapeCategory = itemView.findViewById(R.id.tvShapeCategory);
            btnEdit = itemView.findViewById(R.id.btnEditShape);
            btnDelete = itemView.findViewById(R.id.btnDeleteShape);
        }

        public void bind(final Shape shape, final OnItemClickListener listener) {
            tvShapeId.setText("ID: " + shape.id);
            tvShapeName.setText("Tên: " + shape.name);
            tvShapeCategory.setText("Phân loại: " + shape.category);

            Glide.with(itemView.getContext())
                    .load(new File(shape.imagePath))
                    .placeholder(R.drawable.ic_image_placeholder) // Tạo drawable này
                    .error(R.drawable.ic_image_placeholder)       // Tạo drawable này
                    .into(imgShape);

            btnEdit.setOnClickListener(v -> listener.onEditClick(shape));
            btnDelete.setOnClickListener(v -> listener.onDeleteClick(shape));
        }
    }
}