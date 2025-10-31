package com.example.paintapp.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.paintapp.R;
import com.example.paintapp.data.model.Shape;

import java.io.File;
import java.util.List;

public class ShapeSelectionAdapter extends RecyclerView.Adapter<ShapeSelectionAdapter.ShapeViewHolder> {

    private List<Shape> shapeList;
    private OnShapeSelectedListener listener;

    public interface OnShapeSelectedListener {
        void onShapeSelected(Shape shape);
    }

    public ShapeSelectionAdapter(List<Shape> shapeList, OnShapeSelectedListener listener) {
        this.shapeList = shapeList;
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
        Shape shape = shapeList.get(position);
        holder.tvShapeName.setText(shape.name);
        Glide.with(holder.itemView.getContext()).load(new File(shape.imagePath)).into(holder.imgShape);
        holder.itemView.setOnClickListener(v -> listener.onShapeSelected(shape));
    }

    @Override
    public int getItemCount() {
        return shapeList.size();
    }

    static class ShapeViewHolder extends RecyclerView.ViewHolder {
        ImageView imgShape;
        TextView tvShapeName;
        public ShapeViewHolder(@NonNull View itemView) {
            super(itemView);
            imgShape = itemView.findViewById(R.id.imgShape);
            tvShapeName = itemView.findViewById(R.id.tvShapeName);
            // Ẩn các nút không cần thiết trong dialog
            itemView.findViewById(R.id.btnEditShape).setVisibility(View.GONE);
            itemView.findViewById(R.id.btnDeleteShape).setVisibility(View.GONE);
            itemView.findViewById(R.id.tvShapeId).setVisibility(View.GONE);
            itemView.findViewById(R.id.tvShapeCategory).setVisibility(View.GONE);
        }
    }
}