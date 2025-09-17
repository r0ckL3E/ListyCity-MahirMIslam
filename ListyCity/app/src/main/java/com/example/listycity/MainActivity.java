package com.example.listycity;

import android.app.AlertDialog;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.Bundle;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Button;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.Arrays;

public class MainActivity extends AppCompatActivity {

    RecyclerView recyclerView;
    CityAdapter adapter;
    ArrayList<String> dataList;
    EditText editText;
    Button addButton;

    // For swipe buttons
    private RectF deleteButtonBounds = null;
    private RectF renameButtonBounds = null;
    private RectF reorderButtonBounds = null;
    private int swipedPos = -1;

    // Keep a reference to ItemTouchHelper so we can start drag
    private ItemTouchHelper itemTouchHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        recyclerView = findViewById(R.id.recycler_view);
        editText = findViewById(R.id.editText);
        addButton = findViewById(R.id.button);

        String[] cities = {"Dhaka", "Vancouver", "Moscow", "Berlin", "Vienna",
                "Tokyo", "Beijing", "Osaka", "New Delhi"};
        dataList = new ArrayList<>(Arrays.asList(cities));

        adapter = new CityAdapter(dataList);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        addButton.setOnClickListener(v -> {
            String newCity = editText.getText().toString().trim();
            if (!newCity.isEmpty()) {
                dataList.add(newCity);
                adapter.notifyItemInserted(dataList.size() - 1);
                recyclerView.scrollToPosition(dataList.size() - 1);
                editText.setText("");
            }
        });

        // 🔑 Swipe + Drag handler
        ItemTouchHelper.SimpleCallback simpleCallback = new ItemTouchHelper.SimpleCallback(
                ItemTouchHelper.UP | ItemTouchHelper.DOWN, // enable dragging
                ItemTouchHelper.LEFT // swipe left for buttons
        ) {
            @Override
            public boolean onMove(@NonNull RecyclerView recyclerView,
                                  @NonNull RecyclerView.ViewHolder viewHolder,
                                  @NonNull RecyclerView.ViewHolder target) {
                int fromPos = viewHolder.getAdapterPosition();
                int toPos = target.getAdapterPosition();

                String city = dataList.remove(fromPos);
                dataList.add(toPos, city);
                adapter.notifyItemMoved(fromPos, toPos);

                return true;
            }

            @Override
            public void onSwiped(@NonNull RecyclerView.ViewHolder viewHolder, int direction) {
                swipedPos = viewHolder.getAdapterPosition();
                // leave buttons visible
            }

            @Override
            public void onChildDraw(@NonNull Canvas c,
                                    @NonNull RecyclerView recyclerView,
                                    @NonNull RecyclerView.ViewHolder viewHolder,
                                    float dX, float dY,
                                    int actionState, boolean isCurrentlyActive) {
                if (actionState == ItemTouchHelper.ACTION_STATE_SWIPE && dX < 0) {
                    View itemView = viewHolder.itemView;
                    int buttonWidth = 200;
                    int itemHeight = itemView.getHeight();
                    float textY = itemView.getTop() + itemHeight / 2f + 15;

                    Paint paint = new Paint();
                    paint.setTextSize(40);
                    paint.setTextAlign(Paint.Align.CENTER);

                    // Rename (blue)
                    renameButtonBounds = new RectF(
                            itemView.getRight() - 3 * buttonWidth, itemView.getTop(),
                            itemView.getRight() - 2 * buttonWidth, itemView.getBottom());
                    paint.setColor(Color.BLUE);
                    c.drawRect(renameButtonBounds, paint);
                    paint.setColor(Color.WHITE);
                    c.drawText("Rename", renameButtonBounds.centerX(), textY, paint);

                    // Delete (red)
                    deleteButtonBounds = new RectF(
                            itemView.getRight() - 2 * buttonWidth, itemView.getTop(),
                            itemView.getRight() - buttonWidth, itemView.getBottom());
                    paint.setColor(Color.RED);
                    c.drawRect(deleteButtonBounds, paint);
                    paint.setColor(Color.WHITE);
                    c.drawText("Delete", deleteButtonBounds.centerX(), textY, paint);

                    // Reorder (gray handle)
                    reorderButtonBounds = new RectF(
                            itemView.getRight() - buttonWidth, itemView.getTop(),
                            itemView.getRight(), itemView.getBottom());
                    paint.setColor(Color.DKGRAY);
                    c.drawRect(reorderButtonBounds, paint);
                    paint.setColor(Color.WHITE);
                    c.drawText("☰", reorderButtonBounds.centerX(), textY, paint);

                } else {
                    deleteButtonBounds = null;
                    renameButtonBounds = null;
                    reorderButtonBounds = null;
                }

                super.onChildDraw(c, recyclerView, viewHolder, dX, dY, actionState, isCurrentlyActive);
            }

            @Override
            public void onChildDrawOver(@NonNull Canvas c,
                                        @NonNull RecyclerView recyclerView,
                                        @NonNull RecyclerView.ViewHolder viewHolder,
                                        float dX, float dY,
                                        int actionState, boolean isCurrentlyActive) {
                super.onChildDrawOver(c, recyclerView, viewHolder, dX, dY, actionState, isCurrentlyActive);

                recyclerView.setOnTouchListener((v, event) -> {
                    if (swipedPos >= 0) {
                        if (event.getAction() == MotionEvent.ACTION_UP) {
                            if (deleteButtonBounds != null && deleteButtonBounds.contains(event.getX(), event.getY())) {
                                String removed = dataList.remove(swipedPos);
                                adapter.notifyItemRemoved(swipedPos);
                                Toast.makeText(MainActivity.this, removed + " deleted", Toast.LENGTH_SHORT).show();
                            } else if (renameButtonBounds != null && renameButtonBounds.contains(event.getX(), event.getY())) {
                                showRenameDialog(swipedPos);
                            }
                            swipedPos = -1;
                            deleteButtonBounds = null;
                            renameButtonBounds = null;
                            reorderButtonBounds = null;
                            adapter.notifyDataSetChanged();
                        } else if (event.getAction() == MotionEvent.ACTION_DOWN) {
                            if (reorderButtonBounds != null && reorderButtonBounds.contains(event.getX(), event.getY())) {
                                RecyclerView.ViewHolder holder = recyclerView.findViewHolderForAdapterPosition(swipedPos);
                                if (holder != null) {
                                    itemTouchHelper.startDrag(holder);
                                }
                            }
                        }
                    }
                    return false;
                });
            }
        };

        itemTouchHelper = new ItemTouchHelper(simpleCallback);
        itemTouchHelper.attachToRecyclerView(recyclerView);
    }

    private void showRenameDialog(int pos) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Rename City");

        final EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_TEXT);
        input.setText(dataList.get(pos));
        builder.setView(input);

        builder.setPositiveButton("OK", (dialog, which) -> {
            dataList.set(pos, input.getText().toString());
            adapter.notifyItemChanged(pos);
        });
        builder.setNegativeButton("Cancel", (dialog, which) -> dialog.cancel());

        builder.show();
    }

    // Adapter
    private class CityAdapter extends RecyclerView.Adapter<CityAdapter.ViewHolder> {
        private final ArrayList<String> items;

        CityAdapter(ArrayList<String> data) { items = data; }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.content, parent, false);
            return new ViewHolder(v);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            holder.content.setText(items.get(position));
        }

        @Override
        public int getItemCount() { return items.size(); }

        class ViewHolder extends RecyclerView.ViewHolder {
            TextView content;
            ViewHolder(@NonNull View itemView) {
                super(itemView);
                content = itemView.findViewById(R.id.content_view);
            }
        }
    }
}
