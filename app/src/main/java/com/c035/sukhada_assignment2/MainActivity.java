package com.c035.sukhada_assignment2;

import android.app.AlertDialog;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {
    private EditText edtTask;
    private Spinner spinnerPriority;
    private Button btnAddTask;
    private RecyclerView recyclerView;
    private DatabaseReference database;
    private List<Task> taskList;
    private TaskAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        edtTask = findViewById(R.id.edtTask);
        spinnerPriority = findViewById(R.id.spinnerPriority);
        btnAddTask = findViewById(R.id.btnAddTask);
        recyclerView = findViewById(R.id.recyclerView);
        database = FirebaseDatabase.getInstance().getReference("tasks");
        taskList = new ArrayList<>();
        adapter = new TaskAdapter(this, taskList);

        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        btnAddTask.setOnClickListener(v -> {
            String description = edtTask.getText().toString();
            String priority = spinnerPriority.getSelectedItem().toString();

            if (description.isEmpty()) {
                Toast.makeText(this, "Enter task", Toast.LENGTH_SHORT).show();
                return;
            }

            String taskId = database.push().getKey();
            if (taskId == null) {
                Toast.makeText(this, "Failed to generate task ID", Toast.LENGTH_SHORT).show();
                return;
            }

            Task task = new Task(taskId, description, priority);
            database.child(taskId).setValue(task)
                    .addOnSuccessListener(unused -> {
                        Toast.makeText(this, "Task added!", Toast.LENGTH_SHORT).show();
                        Log.d("FIREBASE", "Task written at: /tasks/" + taskId);
                    })
                    .addOnFailureListener(e -> {
                        Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_LONG).show();
                        Log.e("FIREBASE", "Write failed", e);
                    });
            edtTask.setText("");
        });

        adapter.setOnItemClickListener(task -> showEditDialog(task));

        loadTasks();

        // Swipe to delete
        ItemTouchHelper.SimpleCallback simpleCallback = new ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT | ItemTouchHelper.RIGHT) {
            @Override
            public boolean onMove(RecyclerView recyclerView, RecyclerView.ViewHolder viewHolder, RecyclerView.ViewHolder target) {
                return false;
            }
            @Override
            public void onSwiped(RecyclerView.ViewHolder viewHolder, int direction) {
                int position = viewHolder.getAdapterPosition();
                Task task = taskList.get(position);
                database.child(task.getTaskId()).removeValue();
                taskList.remove(position);
                adapter.notifyItemRemoved(position);
            }
        };
        new ItemTouchHelper(simpleCallback).attachToRecyclerView(recyclerView);
    }

    private void loadTasks() {
        database.orderByChild("priorityValue").addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                taskList.clear();
                for (DataSnapshot taskSnapshot : snapshot.getChildren()) {
                    Task task = taskSnapshot.getValue(Task.class);
                    if (task != null) {
                        taskList.add(task);
                    }
                }
                adapter.notifyDataSetChanged();
            }
            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(MainActivity.this, "Failed to load tasks", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void showEditDialog(Task task) {
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_edit_task, null);
        EditText editDescription = dialogView.findViewById(R.id.editTaskDescription);
        Spinner spinnerEditPriority = dialogView.findViewById(R.id.spinnerEditPriority);

        editDescription.setText(task.getDescription());

        ArrayAdapter<CharSequence> adapterSpinner = ArrayAdapter.createFromResource(this, R.array.priorities, android.R.layout.simple_spinner_item);
        adapterSpinner.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerEditPriority.setAdapter(adapterSpinner);
        if (task.getPriority() != null) {
            int spinnerPosition = adapterSpinner.getPosition(task.getPriority());
            spinnerEditPriority.setSelection(spinnerPosition);
        }

        new AlertDialog.Builder(this)
                .setTitle("Edit Task")
                .setView(dialogView)
                .setPositiveButton("Update", (dialog, which) -> {
                    String newDesc = editDescription.getText().toString();
                    String newPriority = spinnerEditPriority.getSelectedItem().toString();
                    int newPriorityValue = new Task().getPriorityValue(newPriority);

                    if (!newDesc.isEmpty()) {
                        database.child(task.getTaskId()).child("description").setValue(newDesc);
                        database.child(task.getTaskId()).child("priority").setValue(newPriority);
                        database.child(task.getTaskId()).child("priorityValue").setValue(newPriorityValue);
                    }
                })
                .setNegativeButton("Cancel", (dialog, which) -> dialog.cancel())
                .show();
    }
}
