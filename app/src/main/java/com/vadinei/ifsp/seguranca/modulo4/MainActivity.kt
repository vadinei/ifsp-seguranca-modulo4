package com.vadinei.ifsp.seguranca.modulo4

import android.os.Bundle
import android.util.Log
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
import okhttp3.CertificatePinner
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.Executors
import javax.net.ssl.SSLPeerUnverifiedException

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
        val btRequisitarSSLPinning = findViewById<Button?>(R.id.btRecuperarPinSSLPinning)
        val btTestarPinSSLPinning = findViewById<Button?>(R.id.btTestarPinSSLPinning)
        btGravar.setOnClickListener(this)
        btRecuperar.setOnClickListener(this)
        btRequisitarSSLPinning.setOnClickListener(this)
        btTestarPinSSLPinning.setOnClickListener(this)
        val etNome = findViewById<EditText?>(R.id.etNome)
        etNome.requestFocus()
    }

    override fun onClick(v: View) {
        if (v.getId() == R.id.btGravar) {
            prepararGravacao()
        } else if (v.getId() == R.id.btRecuperar) {
            recuperarGravacao()
        } else if (v.getId() in listOf(R.id.btRecuperarPinSSLPinning, R.id.btTestarPinSSLPinning)) {
            val etHost = findViewById<EditText?>(R.id.etHost)
            val host = etHost.getText().toString()
            if (host.trim().isEmpty()) {
                Toast.makeText(this@MainActivity, "Informe a URL do Host", Toast.LENGTH_LONG)
                    .show()
                etHost.requestFocus()
            } else if (v.getId() == R.id.btRecuperarPinSSLPinning) {
                recuperarPinSSLPinning(host)
            } else if (v.getId() == R.id.btTestarPinSSLPinning) {
                testarPinSSLPinning(host)
            }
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

    private fun recuperarGravacao() {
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

    private fun recuperarPinSSLPinning(host: String) {
        val executor = Executors.newSingleThreadExecutor()
        val client = OkHttpClient.Builder().build()
        executor.execute {
            val request = Request.Builder()
                .url(host)
                .build()
            try {
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        runOnUiThread {
                            Toast.makeText(
                                this,
                                "HTTP erro: ${response.code}",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                        return@use
                    }

                    val handshake = response.handshake
                    if (handshake == null) {
                        runOnUiThread {
                            Toast.makeText(
                                this,
                                "Sem handshake TLS.",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                        return@use
                    }

                    handshake.peerCertificates.forEachIndexed { index, certificate ->
                        val pin = CertificatePinner.pin(certificate)
                        Log.d("SSL_PIN", "Cert[$index] = $pin")
                    }

                    runOnUiThread {
                        Toast.makeText(
                            this,
                            "Pins enviados ao Logcat",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            } catch (e: SSLPeerUnverifiedException) {
                Log.e("SSL_PIN", "Falha de pinning: ${e.message}", e)
                runOnUiThread {
                    Toast.makeText(
                        this,
                        "Falha TLS: ${e.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            } catch (e: IOException) {
                Log.e("SSL_PIN", "Erro de rede: ${e.message}", e)
                runOnUiThread {
                    Toast.makeText(
                        this,
                        "Erro de rede: ${e.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    private fun testarPinSSLPinning(host: String) {
        val etPin = findViewById<EditText?>(R.id.etPin)
        val pin = etPin.getText().toString()
        if (pin.trim().isEmpty()) {
            Toast.makeText(this@MainActivity, "Informe o PIN do Certificado", Toast.LENGTH_LONG)
                .show()
            etPin.requestFocus()
        }

        /*
        val certificatePinner = CertificatePinner.Builder()
            .add(
                host,
                //"sha256/4ZQYJw0l6Z+o5u6kHqYh0+Xq7oR7vZ8y9lYw5z3bM0E="
                "sha256/4d148e322c340c264570a8e1715951a1477998f2a0dca6665ed46aebdba422f7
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
    */
    }

}