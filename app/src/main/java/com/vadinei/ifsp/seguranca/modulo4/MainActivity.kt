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
import okhttp3.Call
import okhttp3.Callback
import okhttp3.CertificatePinner
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.IOException
import java.net.URL
import java.security.MessageDigest
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import java.util.concurrent.Executors
import javax.net.ssl.HttpsURLConnection
import javax.net.ssl.SSLPeerUnverifiedException

private const val EMPTY_STRING = ""
private const val EMPTY_TITLE = "Sem título"
private const val FILE_NAME = "secure_prefs"
private const val GOOGLE_CERTIFICATE = "google.crt"
private const val HTTPS_PREFIX = "https://"

private const val SHA_256 = "SHA-256"

private const val X_509 = "X.509"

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

        val btGravar = findViewById<Button>(R.id.btGravar)
        val btRecuperar = findViewById<Button>(R.id.btRecuperar)
        val btRequisitarSSLPinning = findViewById<Button>(R.id.btRecuperarPinSSLPinning)
        val btTestarPinSSLPinning = findViewById<Button>(R.id.btTestarPinSSLPinning)
        val btTestarCertificadoSSLPinning = findViewById<Button>(R.id.btTestarCertificadoSSLPinning)
        btGravar.setOnClickListener(this)
        btRecuperar.setOnClickListener(this)
        btRequisitarSSLPinning.setOnClickListener(this)
        btTestarPinSSLPinning.setOnClickListener(this)
        btTestarCertificadoSSLPinning.setOnClickListener(this)
        val etNome = findViewById<EditText>(R.id.etNome)
        etNome.requestFocus()
    }

    override fun onClick(v: View) {
        if (v.id == R.id.btGravar) {
            prepararGravacao()
        } else if (v.id == R.id.btRecuperar) {
            recuperarGravacao()
        } else if (v.id in listOf(R.id.btRecuperarPinSSLPinning, R.id.btTestarPinSSLPinning, R.id.btTestarCertificadoSSLPinning)) {
            val etHost = findViewById<EditText>(R.id.etHost)
            val host = etHost.getText().toString()
            val hostWithHttps = if (!host.contains(HTTPS_PREFIX, true)) "$HTTPS_PREFIX$host" else host
            if (host.trim().isEmpty()) {
                Toast.makeText(this@MainActivity, "Informe a URL do Host", Toast.LENGTH_LONG)
                    .show()
                etHost.requestFocus()
            } else if (v.id == R.id.btRecuperarPinSSLPinning) {
                recuperarPinSSLPinning(hostWithHttps)
            } else if (v.id == R.id.btTestarPinSSLPinning) {
                testarPinSSLPinning(hostWithHttps)
            } else if (v.id == R.id.btTestarCertificadoSSLPinning) {
                testarCertificadoSSLPinning(hostWithHttps)
            }
        }
    }

    private fun prepararGravacao() {
        val etNome = findViewById<EditText>(R.id.etNome)
        val etRA = findViewById<EditText>(R.id.etRA)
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
            val nome: String? = esp.getString("nome", EMPTY_STRING)
            val ra: String? = esp.getString("ra", EMPTY_STRING)
            val tvNome = findViewById<TextView>(R.id.tvNome)
            val tvRA = findViewById<TextView>(R.id.tvRA)
            tvNome.text = nome
            tvRA.text = ra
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
                        Log.d("SSL_PIN_SEARCH", "Cert[$index] = $pin")
                    }

                    runOnUiThread {
                        Toast.makeText(
                            this,
                            "Pins enviados ao log da aplicação",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            } catch (e: SSLPeerUnverifiedException) {
                Log.e("SSL_PIN_SEARCH", "Falha de pinning: ${e.message}", e)
                runOnUiThread {
                    Toast.makeText(
                        this,
                        "Falha TLS: ${e.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            } catch (e: IOException) {
                Log.e("SSL_PIN_SEARCH", "Erro de rede: ${e.message}", e)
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
        val etPin = findViewById<EditText>(R.id.etPin)
        val pin = etPin.getText().toString()
        if (pin.trim().isEmpty()) {
            Toast.makeText(this@MainActivity, "Informe o PIN do Certificado", Toast.LENGTH_LONG)
                .show()
            etPin.requestFocus()
        } else {
            val hostWithoutHttps = host.replace(HTTPS_PREFIX, EMPTY_STRING)
            val certificatePinner = CertificatePinner.Builder()
                .add(
                    hostWithoutHttps,
                    pin
                )
                .build()

            val client = OkHttpClient.Builder()
                .certificatePinner(certificatePinner)
                .build()

            val request = Request.Builder()
                .url(host)
                .build()

            client.newCall(request).enqueue(object : Callback {

                override fun onFailure(call: Call, e: IOException) {
                    Log.e("SSL_PIN_TEST", "Erro: ${e.message}", e)
                    runOnUiThread {
                        Toast.makeText(
                            this@MainActivity,
                            "O Teste de SSL Pinning falhou ao Host: $host",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }

                override fun onResponse(call: Call, response: Response) {
                    val html = response.body?.string()

                    val title = Regex("<title>(.*?)</title>", RegexOption.IGNORE_CASE)
                        .find(html ?: EMPTY_STRING)
                        ?.groups?.get(1)?.value ?: EMPTY_TITLE

                    runOnUiThread {
                        Toast.makeText(
                            this@MainActivity,
                            "Teste de SSL Pinning realizado com sucesso! <Título: $title>",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                    response.close()
                }
            })
        }
    }

    private fun testarCertificadoSSLPinning(host: String) {
        val executor = Executors.newSingleThreadExecutor()
        executor.execute {
            try {
                val sha256 = MessageDigest.getInstance(SHA_256)
                val inputStream = assets.open(GOOGLE_CERTIFICATE)
                val pinnedCertificate = CertificateFactory.getInstance(X_509)
                    .generateCertificate(inputStream)

                // 🔐 Gerar SHA-256 da chave pública do pinnedCertificate
                val pinnedCertificatePublicKey = pinnedCertificate.publicKey.encoded
                val pinnedCertificateHash = sha256.digest(pinnedCertificatePublicKey)
                val pinnedCertificateBase64 = android.util.Base64.encodeToString(pinnedCertificateHash, android.util.Base64.NO_WRAP)
                val pinnedCertificateHashPin = "sha256/$pinnedCertificateBase64"

                val url = URL(host)
                val connection = url.openConnection() as HttpsURLConnection
                connection.connect()

                val hostPins = mutableListOf<String>()
                // 🔐 Certificados do Host/Servidor
                connection.serverCertificates.forEach { server ->
                    // 🔐 Gerar hash SHA-256 da chave pública
                    val serverPublicKey = server.publicKey.encoded
                    val serverHash = sha256.digest(serverPublicKey)
                    val serverBase64 = android.util.Base64.encodeToString(serverHash, android.util.Base64.NO_WRAP)
                    val serverPin = "sha256/$serverBase64"
                    hostPins.add(serverPin)
                }
                Log.i("SSL_PIN_CERTIFICATE", hostPins.toString())

                runOnUiThread {
                    // Verifica se um dos certificados retornados do servidor correspondem ao certificado fixado
                    // Verifica se o Pin do Certificado em assets é o primeiro retornado do Servidor/Host
                    if (connection.serverCertificates.contains(pinnedCertificate) && pinnedCertificateHashPin == hostPins.first()) {
                        Toast.makeText(
                            this@MainActivity,
                            "Teste do Certificado do Google realizado com sucesso! Certificado encontrado.",
                            Toast.LENGTH_LONG
                        ).show()
                    } else {
                        Toast.makeText(
                            this@MainActivity,
                            "Teste do Certificado do Google falhou! Certificado não encontrado.",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            } catch (e: IOException) {
                Log.e("SSL_PIN_CERTIFICATE", "Erro de rede: ${e.message}", e)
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

}