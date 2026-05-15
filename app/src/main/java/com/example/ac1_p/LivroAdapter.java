package com.example.ac1_p;

import android.app.AlertDialog;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.FirebaseFirestore;

import java.util.List;

public class LivroAdapter extends RecyclerView.Adapter<LivroAdapter.ViewHolder> {

    private List<Livro> livros;

    // Clique curto → editar
    public interface OnItemClickListener {
        void onItemClick(Livro livro);
    }

    private OnItemClickListener clickListener;

    public void setOnItemClickListener(OnItemClickListener listener) {
        this.clickListener = listener;
    }

    public LivroAdapter(List<Livro> livros) {
        this.livros = livros;
    }

    @Override
    public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_livro, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(ViewHolder holder, int pos) {
        Livro livro = livros.get(pos);

        holder.txtItemTitulo.setText(livro.getTitulo());
        holder.txtItemAutor.setText("Autor: " + livro.getAutor());
        holder.txtItemGenero.setText("Gênero: " + livro.getGenero());
        holder.txtItemAno.setText("Ano: " + livro.getAno());
        holder.txtItemStatus.setText("Status: " + livro.getStatus());
        holder.txtItemFavorito.setText(livro.isFavorito() ? "⭐ Favorito" : "");

        // Clique curto → editar
        holder.itemView.setOnClickListener(v -> {
            if (clickListener != null) {
                clickListener.onItemClick(livro);
            }
        });

        // Clique longo → confirmar exclusão
        holder.itemView.setOnLongClickListener(v -> {
            new AlertDialog.Builder(v.getContext())
                    .setTitle("Excluir livro")
                    .setMessage("Deseja excluir \"" + livro.getTitulo() + "\"?")
                    .setPositiveButton("Excluir", (dialog, which) -> {
                        int currentPos = holder.getAdapterPosition();
                        if (currentPos == RecyclerView.NO_ID) return;
                        FirebaseFirestore.getInstance()
                                .collection("livro")
                                .document(livro.getId())
                                .delete()
                                .addOnSuccessListener(aVoid -> {
                                    livros.remove(currentPos);
                                    notifyItemRemoved(currentPos);
                                    Toast.makeText(v.getContext(),
                                            "Livro excluído!", Toast.LENGTH_SHORT).show();
                                })
                                .addOnFailureListener(e ->
                                        Toast.makeText(v.getContext(),
                                                "Erro ao excluir.", Toast.LENGTH_SHORT).show());
                    })
                    .setNegativeButton("Cancelar", null)
                    .show();
            return true;
        });
    }

    @Override
    public int getItemCount() {
        return livros.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView txtItemTitulo, txtItemAutor, txtItemGenero,
                txtItemAno, txtItemStatus, txtItemFavorito;

        public ViewHolder(View itemView) {
            super(itemView);
            txtItemTitulo  = itemView.findViewById(R.id.txtItemTitulo);
            txtItemAutor   = itemView.findViewById(R.id.txtItemAutor);
            txtItemGenero  = itemView.findViewById(R.id.txtItemGenero);
            txtItemAno     = itemView.findViewById(R.id.txtItemAno);
            txtItemStatus  = itemView.findViewById(R.id.txtItemStatus);
            txtItemFavorito = itemView.findViewById(R.id.txtItemFavorito);
        }
    }
}
