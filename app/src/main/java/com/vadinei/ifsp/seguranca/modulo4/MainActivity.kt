package com.vadinei.ifsp.seguranca.modulo4

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import okhttp3.Call
import okhttp3.Callback
import okhttp3.CertificatePinner
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.IOException

private const val FILE_NAME = "secure_prefs"
private const val STRING_EMPTY = ""

class MainActivity : AppCompatActivity(), View.OnClickListener {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        val btGravar = findViewById<Button?>(R.id.btGravar)
        val btRecuperar = findViewById<Button?>(R.id.btRecuperar)
        val btRequisitarSSLPinning = findViewById<Button?>(R.id.btRequisitarSSLPinning)
        btGravar.setOnClickListener(this)
        btRecuperar.setOnClickListener(this)
        btRequisitarSSLPinning.setOnClickListener(this)
        val etNome = findViewById<EditText?>(R.id.etNome)
        etNome.requestFocus()
    }

    override fun onClick(v: View) {
        if (v.getId() == R.id.btGravar) {
            prepararGravacao()
        } else if (v.getId() == R.id.btRecuperar) {
            recuperar()
        } else if (v.getId() == R.id.btRequisitarSSLPinning) {
            requisitarSSLPinning()
        }
    }

    private fun prepararGravacao() {
        val etNome = findViewById<EditText?>(R.id.etNome)
        val etRA = findViewById<EditText?>(R.id.etRA)
        val nome = etNome.getText().toString()
        val ra = etRA.getText().toString()
        if (nome.trim().isEmpty()) {
            Toast.makeText(this, "Informe o seu nome", Toast.LENGTH_LONG)
                .show()
            etNome.requestFocus()
        } else if (ra.trim().isEmpty()) {
            Toast.makeText(this, "Informe o seu RA", Toast.LENGTH_LONG)
                .show()
            etRA.requestFocus()
        } else {
            gravar(nome, ra)
        }
    }

    private fun gravar(nome: String, ra: String) {
        try {
            val masterKey = MasterKey.Builder(this)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()
            val esp = EncryptedSharedPreferences.create(
                this,
                FILE_NAME,
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            ) as EncryptedSharedPreferences
            esp.edit().putString("nome", nome).putString("ra", ra).apply()
            Toast.makeText(this, "Informações gravadas com segurança e sucesso!", Toast.LENGTH_LONG).show()
        } catch (e: Exception) {
            Toast.makeText(this, "Ocorreu um erro ao tentar gravas as informações!", Toast.LENGTH_LONG).show()
            e.printStackTrace()
        }
    }

    private fun recuperar() {
        try {
            val masterKey = MasterKey.Builder(this)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()
            val esp = EncryptedSharedPreferences.create(
                this,
                FILE_NAME,
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            ) as EncryptedSharedPreferences
            val nome: String? = esp.getString("nome", STRING_EMPTY)
            val ra: String? = esp.getString("ra", STRING_EMPTY)
            val tvNome = findViewById<TextView?>(R.id.tvNome)
            val tvRA = findViewById<TextView?>(R.id.tvRA)
            tvNome.setText(nome)
            tvRA.setText(ra)
        } catch (e: Exception) {
            Toast.makeText(this, "Ocorreu um erro ao tentar recuperar as informações!", Toast.LENGTH_LONG).show()
            e.printStackTrace()
        }
    }

    private fun requisitarSSLPinning() {
        val etHost = findViewById<EditText?>(R.id.etHost)
        val host = etHost.getText().toString()
        if (host.trim().isEmpty()) {
            Toast.makeText(this@MainActivity, "Informe a URL do Host", Toast.LENGTH_LONG)
                .show()
            etHost.requestFocus()
        } else {
            val certificatePinner = CertificatePinner.Builder()
                .add(
                    host,
                    "sha256/AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=" // Verificar depois os reais
                )
                .build()

            val client = OkHttpClient.Builder()
                .certificatePinner(certificatePinner)
                .build()

            val request = Request.Builder()
                .url("https://$host")
                .build()

            client.newCall(request).enqueue(object : Callback {

                override fun onFailure(call: Call, e: IOException) {
                    runOnUiThread {
                        Toast.makeText(
                            this@MainActivity,
                            "Erro: ${e.message}",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }

                override fun onResponse(call: Call, response: Response) {
                    runOnUiThread {
                        Toast.makeText(
                            this@MainActivity,
                            "Sucesso: ${response.code}",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                    response.close()
                }
            })
        }
    }

}