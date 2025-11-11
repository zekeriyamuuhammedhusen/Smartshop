package com.example.smartshop;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MainActivity extends AppCompatActivity {

    private EditText edtName, edtPrice;
    private Button btnAdd, btnUpdate, btnDelete, btnRefresh;
    private RecyclerView recyclerView;

    private FirebaseFirestore db;
    private ProductAdapter adapter;
    private List<Product> productList = new ArrayList<>();
    private String selectedProductId = null;

    private ListenerRegistration productListener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Initialize Views
        edtName = findViewById(R.id.edtName);
        edtPrice = findViewById(R.id.edtPrice);
        btnAdd = findViewById(R.id.btnAdd);
        btnUpdate = findViewById(R.id.btnUpdate);
        btnDelete = findViewById(R.id.btnDelete);

        // Add a new Refresh Button in XML and link here
        btnRefresh = findViewById(R.id.btnRefresh);

        recyclerView = findViewById(R.id.recyclerProducts);

        // Firestore instance
        db = FirebaseFirestore.getInstance();

        // Adapter
        adapter = new ProductAdapter(productList, product -> {
            edtName.setText(product.getName());
            edtPrice.setText(product.getPrice());
            selectedProductId = product.getId();
        });

        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        // Button Click Listeners
        btnAdd.setOnClickListener(v -> addProduct());
        btnUpdate.setOnClickListener(v -> updateProduct());
        btnDelete.setOnClickListener(v -> deleteProduct());
        btnRefresh.setOnClickListener(v -> refreshProducts());

        // Setup real-time listener
        setupProductListener();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (productListener != null) {
            productListener.remove(); // Stop listener when activity destroyed
        }
    }

    // Real-time listener
    private void setupProductListener() {
        productListener = db.collection("products")
                .addSnapshotListener((snapshot, e) -> {
                    if (e != null) {
                        Toast.makeText(this, "Error loading products", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    productList.clear();
                    if (snapshot != null) {
                        for (var doc : snapshot.getDocuments()) {
                            Product p = doc.toObject(Product.class);
                            if (p != null) {
                                p.setId(doc.getId());
                                productList.add(p);
                            }
                        }
                        adapter.notifyDataSetChanged();
                    }
                });
    }

    // Refresh manually
    private void refreshProducts() {
        Toast.makeText(this, "Refreshing...", Toast.LENGTH_SHORT).show();
        // Firestore snapshot listener auto-updates, but we can force reload by re-attaching listener
        if (productListener != null) productListener.remove();
        setupProductListener();
    }

    // Add Product
    private void addProduct() {
        String name = edtName.getText().toString().trim();
        String price = edtPrice.getText().toString().trim();

        if (name.isEmpty() || price.isEmpty()) {
            Toast.makeText(this, "Enter name and price", Toast.LENGTH_SHORT).show();
            return;
        }

        Map<String, Object> data = new HashMap<>();
        data.put("name", name);
        data.put("price", price);

        db.collection("products").add(data)
                .addOnSuccessListener(docRef -> {
                    Toast.makeText(this, "Product Added", Toast.LENGTH_SHORT).show();
                    edtName.setText("");
                    edtPrice.setText("");
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Error adding product", Toast.LENGTH_SHORT).show());
    }

    // Update Product
    private void updateProduct() {
        if (selectedProductId == null) {
            Toast.makeText(this, "Select product to update", Toast.LENGTH_SHORT).show();
            return;
        }

        String name = edtName.getText().toString().trim();
        String price = edtPrice.getText().toString().trim();

        if (name.isEmpty() || price.isEmpty()) {
            Toast.makeText(this, "Enter name and price", Toast.LENGTH_SHORT).show();
            return;
        }

        DocumentReference ref = db.collection("products").document(selectedProductId);
        ref.update("name", name, "price", price)
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(this, "Product Updated", Toast.LENGTH_SHORT).show();
                    edtName.setText("");
                    edtPrice.setText("");
                    selectedProductId = null;
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Error updating product", Toast.LENGTH_SHORT).show());
    }

    // Delete Product
    private void deleteProduct() {
        if (selectedProductId == null) {
            Toast.makeText(this, "Select product to delete", Toast.LENGTH_SHORT).show();
            return;
        }

        db.collection("products").document(selectedProductId).delete()
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(this, "Product Deleted", Toast.LENGTH_SHORT).show();
                    edtName.setText("");
                    edtPrice.setText("");
                    selectedProductId = null;
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Error deleting product", Toast.LENGTH_SHORT).show());
    }
}
