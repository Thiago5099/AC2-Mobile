package com.example.ac1_p;

import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private FirebaseFirestore db;

    // Formulário
    private EditText txtTitulo, txtAutor, txtNumberAno;
    private Spinner spinnerGenero, spinnerStatus;
    private CheckBox checkBoxFavorito;
    private Button buttonSalvar;

    // Filtro + Lista
    private Spinner spinnerFiltro;
    private RecyclerView recyclerLivros;

    private List<Livro> listaLivros = new ArrayList<>();
    private List<Livro> listaFiltrada = new ArrayList<>();
    private LivroAdapter adapter;
    private Livro livroEditando = null;

    // Opção "Todos" para o filtro
    private static final String FILTRO_TODOS = "Todos";

    // Listener em tempo real do Firestore
    private ListenerRegistration firestoreListener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        db = FirebaseFirestore.getInstance();

        // Vincular campos do formulário
        txtTitulo        = findViewById(R.id.txtTitulo);
        txtAutor         = findViewById(R.id.txtAutor);
        txtNumberAno     = findViewById(R.id.txtNumberAno);
        spinnerGenero    = findViewById(R.id.spinnerGenero);
        spinnerStatus    = findViewById(R.id.spinnerStatus);
        checkBoxFavorito = findViewById(R.id.checkBoxFavorito);
        buttonSalvar     = findViewById(R.id.buttonSalvar);
        spinnerFiltro    = findViewById(R.id.spinnerFiltro);
        recyclerLivros   = findViewById(R.id.recyclerLivros);

        // RecyclerView
        recyclerLivros.setLayoutManager(new LinearLayoutManager(this));
        adapter = new LivroAdapter(listaFiltrada);
        recyclerLivros.setAdapter(adapter);

        // Clique curto: carregar dados para edição
        adapter.setOnItemClickListener(livro -> {
            txtTitulo.setText(livro.getTitulo());
            txtAutor.setText(livro.getAutor());
            txtNumberAno.setText(String.valueOf(livro.getAno()));
            checkBoxFavorito.setChecked(livro.isFavorito());
            setSpinnerByValue(spinnerGenero, livro.getGenero());
            setSpinnerByValue(spinnerStatus, livro.getStatus());
            livroEditando = livro;
            buttonSalvar.setText("Atualizar Livro");
        });

        // Filtro por gênero
        spinnerFiltro.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                aplicarFiltro(parent.getItemAtPosition(position).toString());
            }
            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        buttonSalvar.setOnClickListener(v -> salvarLivro());

        // Carregar dados em tempo real
        iniciarListenerFirestore();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (firestoreListener != null) {
            firestoreListener.remove();
        }
    }

    /** Listener em tempo real: atualiza a lista sempre que o Firestore mudar */
    private void iniciarListenerFirestore() {
        firestoreListener = db.collection("livro")
                .addSnapshotListener((snapshots, error) -> {
                    if (error != null) {
                        Toast.makeText(this, "Erro ao carregar livros.", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    listaLivros.clear();
                    if (snapshots != null) {
                        for (QueryDocumentSnapshot doc : snapshots) {
                            Livro livro = doc.toObject(Livro.class);
                            livro.setId(doc.getId());
                            listaLivros.add(livro);
                        }
                    }
                    // Reaplicar filtro atual
                    String filtroAtual = spinnerFiltro.getSelectedItem() != null
                            ? spinnerFiltro.getSelectedItem().toString()
                            : FILTRO_TODOS;
                    aplicarFiltro(filtroAtual);
                });
    }

    /** Filtra a lista exibida conforme o gênero selecionado */
    private void aplicarFiltro(String genero) {
        listaFiltrada.clear();
        if (FILTRO_TODOS.equals(genero)) {
            listaFiltrada.addAll(listaLivros);
        } else {
            for (Livro livro : listaLivros) {
                if (genero.equals(livro.getGenero())) {
                    listaFiltrada.add(livro);
                }
            }
        }
        adapter.notifyDataSetChanged();
    }

    /** Salva ou atualiza um livro após validação */
    private void salvarLivro() {
        String titulo  = txtTitulo.getText().toString().trim();
        String autor   = txtAutor.getText().toString().trim();
        String anoStr  = txtNumberAno.getText().toString().trim();
        String genero  = spinnerGenero.getSelectedItem().toString();
        String status  = spinnerStatus.getSelectedItem().toString();
        boolean favorito = checkBoxFavorito.isChecked();

        // Validações
        if (titulo.isEmpty()) {
            txtTitulo.setError("Informe o título do livro.");
            txtTitulo.requestFocus();
            return;
        }
        if (autor.isEmpty()) {
            txtAutor.setError("Informe o autor do livro.");
            txtAutor.requestFocus();
            return;
        }
        if (anoStr.isEmpty()) {
            txtNumberAno.setError("Informe o ano de publicação.");
            txtNumberAno.requestFocus();
            return;
        }
        // Validar spinners (posição 0 = item padrão "Selecione...")
        if (spinnerGenero.getSelectedItemPosition() == 0) {
            Toast.makeText(this, "Selecione um gênero.", Toast.LENGTH_SHORT).show();
            return;
        }
        if (spinnerStatus.getSelectedItemPosition() == 0) {
            Toast.makeText(this, "Selecione um status de leitura.", Toast.LENGTH_SHORT).show();
            return;
        }

        int ano = Integer.parseInt(anoStr);

        if (livroEditando == null) {
            // CADASTRO
            Livro novoLivro = new Livro(null, titulo, autor, genero, ano, status, favorito);
            db.collection("livro")
                    .add(novoLivro)
                    .addOnSuccessListener(doc -> {
                        Toast.makeText(this, "Livro salvo!", Toast.LENGTH_SHORT).show();
                        limparCampos();
                    })
                    .addOnFailureListener(e ->
                            Toast.makeText(this, "Erro ao salvar.", Toast.LENGTH_SHORT).show());
        } else {
            // ATUALIZAÇÃO
            livroEditando.setTitulo(titulo);
            livroEditando.setAutor(autor);
            livroEditando.setAno(ano);
            livroEditando.setGenero(genero);
            livroEditando.setStatus(status);
            livroEditando.setFavorito(favorito);
            db.collection("livro")
                    .document(livroEditando.getId())
                    .set(livroEditando)
                    .addOnSuccessListener(aVoid -> {
                        Toast.makeText(this, "Livro atualizado!", Toast.LENGTH_SHORT).show();
                        limparCampos();
                    })
                    .addOnFailureListener(e ->
                            Toast.makeText(this, "Erro ao atualizar.", Toast.LENGTH_SHORT).show());
        }
    }

    /** Limpa todos os campos do formulário */
    private void limparCampos() {
        txtTitulo.setText("");
        txtAutor.setText("");
        txtNumberAno.setText("");
        txtTitulo.setError(null);
        txtAutor.setError(null);
        txtNumberAno.setError(null);
        spinnerGenero.setSelection(0);
        spinnerStatus.setSelection(0);
        checkBoxFavorito.setChecked(false);
        livroEditando = null;
        buttonSalvar.setText("Salvar Livro");
    }

    /** Seleciona um item no Spinner pelo seu valor textual */
    private void setSpinnerByValue(Spinner spinner, String value) {
        ArrayAdapter adapter = (ArrayAdapter) spinner.getAdapter();
        if (adapter == null) return;
        for (int i = 0; i < adapter.getCount(); i++) {
            if (adapter.getItem(i).toString().equals(value)) {
                spinner.setSelection(i);
                return;
            }
        }
    }
}