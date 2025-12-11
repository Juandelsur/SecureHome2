package com.example.securehome2 // <--- ¡VERIFICA TU PAQUETE!

// Importaciones necesarias para manejo de Bluetooth, UI (Compose) y Permisos de Android
import android.Manifest
import android.bluetooth.*
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import java.util.*

/**
 * MainActivity: Punto de entrada de la aplicación.
 * Gestiona el ciclo de vida de la actividad y configura la interfaz de usuario (Compose).
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Configuramos el contenido visual usando Jetpack Compose
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    AppNavigation()
                }
            }
        }
    }
}

// ============================================================================================
// CONFIGURACIÓN BLE (CONSTANTES GLOBALES)
// ============================================================================================
/*
 * UUIDs (Universally Unique Identifiers):
 * Estos identificadores son el estándar de fábrica para módulos chinos tipo HM-10, AT-09 y JDY.
 * - SERVICE_UUID (FFE0): Es el "Servicio Serial" propietario.
 * - CHAR_UUID (FFE1): Es la "Característica" donde escribimos (TX) y leemos (RX) datos.
 *
 * NOTA TÉCNICA: A diferencia del Bluetooth Clásico que usa puertos, BLE usa esta jerarquía.
 */
val SERVICE_UUID = UUID.fromString("0000FFE0-0000-1000-8000-00805F9B34FB")
val CHAR_UUID = UUID.fromString("0000FFE1-0000-1000-8000-00805F9B34FB")

// Variables Globales para mantener la sesión Bluetooth activa entre recomposiciones de UI
var bluetoothGatt: BluetoothGatt? = null
var writeCharacteristic: BluetoothGattCharacteristic? = null

/**
 * AppNavigation: Gestor de flujo simple.
 * Controla si mostramos la pantalla de Login o el Panel de Control.
 */
@Composable
fun AppNavigation() {
    var isLoggedIn by remember { mutableStateOf(false) }
    if (!isLoggedIn) LoginScreen { isLoggedIn = true } else ControlScreen { isLoggedIn = false }
}

// ============================================================================================
// PANTALLA 1: LOGIN (Simulación de Seguridad)
// ============================================================================================
@Composable
fun LoginScreen(onLoginSuccess: () -> Unit) {
    var user by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var isError by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("SecureHome BLE", style = MaterialTheme.typography.headlineMedium)
        Spacer(modifier = Modifier.height(24.dp))

        // Campo Usuario
        OutlinedTextField(
            value = user,
            onValueChange = { user = it },
            label = { Text("Usuario") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))

        // Campo Contraseña (Oculta caracteres)
        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Contraseña") },
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        // Feedback de error en rojo
        if (isError) Text("Credenciales Incorrectas", color = Color.Red, modifier = Modifier.padding(top = 8.dp))

        Spacer(modifier = Modifier.height(24.dp))

        // Botón de Validación
        Button(
            onClick = {
                // Validación hardcodeada para demostración académica
                if (user.isNotEmpty() && password == "1234") onLoginSuccess() else isError = true
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("INGRESAR")
        }
    }
}

// ============================================================================================
// PANTALLA 2: CONTROL Y LÓGICA BLE (GATT)
// ============================================================================================
@Composable
fun ControlScreen(onLogout: () -> Unit) {
    val context = LocalContext.current

    // Estados reactivos para actualizar la UI
    var connectionStatus by remember { mutableStateOf("Desconectado") }
    var isConnected by remember { mutableStateOf(false) }

    // Lista mutable para almacenar dispositivos encontrados en tiempo real
    val foundDevices = remember { mutableStateListOf<BluetoothDevice>() }
    var isScanning by remember { mutableStateOf(false) }

    // Adaptador Bluetooth del sistema
    val adapter = BluetoothAdapter.getDefaultAdapter()

    // ----------------------------------------------------------------------------------------
    // CALLBACK DE ESCANEO (Bluetooth Low Energy)
    // Se ejecuta cada vez que el celular detecta una señal BLE en el aire.
    // ----------------------------------------------------------------------------------------
    val scanCallback = remember {
        object : ScanCallback() {
            override fun onScanResult(callbackType: Int, result: ScanResult) {
                val device = result.device
                // FILTRO DE DUPLICADOS:
                // Los dispositivos BLE emiten señales constantemente. Si ya lo tenemos en la lista,
                // no lo agregamos de nuevo para evitar parpadeos en la UI.
                if (!foundDevices.any { it.address == device.address }) {
                    foundDevices.add(device)
                }
            }
        }
    }

    // ----------------------------------------------------------------------------------------
    // CALLBACK GATT (Gestor de Conexión)
    // Maneja los eventos de cambio de estado (Conectado/Desconectado) y descubrimiento de servicios.
    // ----------------------------------------------------------------------------------------
    val gattCallback = remember {
        object : BluetoothGattCallback() {

            // Evento 1: Cambio de estado físico (Conectó o Desconectó)
            override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
                if (newState == BluetoothProfile.STATE_CONNECTED) {
                    // IMPORTANTE: BLE requiere ejecutarse en el Hilo Principal (UI Thread) para actualizar textos
                    Handler(Looper.getMainLooper()).post { connectionStatus = "Buscando Servicios..." }

                    // PASO CRUCIAL: Una vez conectados, debemos preguntar al dispositivo "¿Qué sabes hacer?"
                    // Esto inicia la búsqueda de UUIDs (Servicios).
                    if (ActivityCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED) {
                        gatt.discoverServices()
                    }
                } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                    Handler(Looper.getMainLooper()).post {
                        connectionStatus = "Desconectado"
                        isConnected = false
                    }
                }
            }

            // Evento 2: Servicios Descubiertos
            // Aquí es donde verificamos si el dispositivo es realmente el HM-10 que buscamos.
            override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
                if (status == BluetoothGatt.GATT_SUCCESS) {
                    // Buscamos específicamente el Servicio FFE0
                    val service = gatt.getService(SERVICE_UUID)
                    if (service != null) {
                        // Dentro del servicio, buscamos la Característica de Escritura FFE1
                        val characteristic = service.getCharacteristic(CHAR_UUID)
                        if (characteristic != null) {
                            // ¡ÉXITO! Guardamos las referencias globales para usar después
                            writeCharacteristic = characteristic
                            bluetoothGatt = gatt

                            Handler(Looper.getMainLooper()).post {
                                connectionStatus = "Conectado (HM-10)"
                                isConnected = true
                                Toast.makeText(context, "Listo para controlar", Toast.LENGTH_SHORT).show()
                            }
                        }
                    } else {
                        // Si conecta pero no tiene el servicio FFE0, no es nuestro módulo.
                        Handler(Looper.getMainLooper()).post { connectionStatus = "Error: No es HM-10" }
                    }
                }
            }
        }
    }

    // ----------------------------------------------------------------------------------------
    // GESTIÓN DE PERMISOS (Compatibilidad Android 12 vs Android 11)
    // ----------------------------------------------------------------------------------------
    val permissionsToRequest = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        // Android 12+: Requiere permisos explícitos de SCAN y CONNECT
        arrayOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT, Manifest.permission.ACCESS_FINE_LOCATION)
    } else {
        // Android 11-: Requiere permisos de Bluetooth Legacy y UBICACIÓN (Obligatorio para escanear)
        arrayOf(Manifest.permission.BLUETOOTH, Manifest.permission.BLUETOOTH_ADMIN, Manifest.permission.ACCESS_FINE_LOCATION)
    }

    // Launcher para solicitar permisos al usuario
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { }

    // ----------------------------------------------------------------------------------------
    // INTERFAZ DE USUARIO (UI)
    // ----------------------------------------------------------------------------------------
    Column(modifier = Modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("Control LED (App Docente)", style = MaterialTheme.typography.headlineSmall)

        // Tarjeta de Estado
        Card(
            colors = CardDefaults.cardColors(containerColor = if (isConnected) Color(0xFFE8F5E9) else Color(0xFFF5F5F5)),
            modifier = Modifier.fillMaxWidth().padding(8.dp)
        ) {
            Text("Estado: $connectionStatus", modifier = Modifier.padding(16.dp), color = if (isConnected) Color(0xFF2E7D32) else Color.Gray)
        }

        if (!isConnected) {
            Spacer(modifier = Modifier.height(10.dp))

            // BOTÓN DE ESCANEO
            Button(onClick = {
                // Chequeo de seguridad: No escanear sin permiso de ubicación
                if (ActivityCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                    permissionLauncher.launch(permissionsToRequest)
                    return@Button
                }

                // Limpieza e inicio de escaneo
                foundDevices.clear()
                isScanning = true
                connectionStatus = "Escaneando..."
                adapter.bluetoothLeScanner.startScan(scanCallback)

                // Temporizador: Detener escaneo a los 8 segundos para ahorrar batería
                Handler(Looper.getMainLooper()).postDelayed({
                    if (ActivityCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_SCAN) == PackageManager.PERMISSION_GRANTED) {
                        adapter.bluetoothLeScanner.stopScan(scanCallback)
                        isScanning = false
                        if(!isConnected) connectionStatus = "Escaneo finalizado"
                    }
                }, 8000)
            }) { Text(if(isScanning) "ESCANEANDO..." else "ESCANEAR BLE") }

            // LISTA DE DISPOSITIVOS
            LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth().padding(vertical = 8.dp)) {
                items(foundDevices) { device ->
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(4.dp).clickable {
                            // AL TOCAR UN DISPOSITIVO:
                            // 1. Detenemos el escaneo (Buenas prácticas)
                            if (ActivityCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_SCAN) == PackageManager.PERMISSION_GRANTED) {
                                adapter.bluetoothLeScanner.stopScan(scanCallback)
                                isScanning = false
                            }
                            connectionStatus = "Conectando..."

                            // 2. Iniciamos conexión GATT
                            if (ActivityCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED) {
                                // autoConnect = false para forzar conexión directa rápida
                                device.connectGatt(context, false, gattCallback)
                            }
                        },
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFE3F2FD))
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(device.name ?: "Sin Nombre", style = MaterialTheme.typography.titleMedium)
                            Text(device.address, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        } else {
            // PANEL DE CONTROL (VISIBLE SOLO AL CONECTAR)
            Spacer(modifier = Modifier.height(20.dp))

            // Botón Desconectar
            Button(colors = ButtonDefaults.buttonColors(containerColor = Color.Red), onClick = {
                if (ActivityCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED) {
                    bluetoothGatt?.disconnect()
                }
                isConnected = false
                connectionStatus = "Desconectado"
            }) { Text("DESCONECTAR") }

            Spacer(modifier = Modifier.height(20.dp))

            // Botones de Acción
            Row(horizontalArrangement = Arrangement.SpaceEvenly, modifier = Modifier.fillMaxWidth()) {
                Button(onClick = { enviarBLE("1", context) }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50))) { Text("ENCENDER") }
                Button(onClick = { enviarBLE("0", context) }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF44336))) { Text("APAGAR") }
            }
        }
    }
}

// ----------------------------------------------------------------------------------------
// FUNCIÓN DE ENVÍO DE DATOS
// Escribe el valor ("1" o "0") en la Característica FFE1 del módulo HM-10.
// ----------------------------------------------------------------------------------------
fun enviarBLE(cmd: String, context: Context) {
    if (bluetoothGatt != null && writeCharacteristic != null) {
        if (ActivityCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED) {

            // Compatibilidad API 33 (Android 13 Tiramisu) vs Antiguos
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                bluetoothGatt?.writeCharacteristic(writeCharacteristic!!, cmd.toByteArray(), BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT)
            } else {
                writeCharacteristic?.value = cmd.toByteArray()
                // Usamos el tipo de escritura por defecto para asegurar compatibilidad con HM-10
                bluetoothGatt?.writeCharacteristic(writeCharacteristic)
            }
            Toast.makeText(context, "Enviado: $cmd", Toast.LENGTH_SHORT).show()
        }
    }
}