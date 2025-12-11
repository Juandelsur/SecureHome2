# 🏠 SecureHome2 (Versión BLE)

**Proyecto de Control Domótico vía Bluetooth Low Energy (BLE)**
*Autor: Juan "El que venció al XML" & Compañía*

## 📖 Descripción
SecureHome2 es una aplicación Android nativa desarrollada en **Kotlin** con **Jetpack Compose**. Permite controlar un sistema de iluminación (simulado con un LED) conectado a un Arduino mediante un módulo Bluetooth.

**⚠️ NOTA IMPORTANTE DE ARQUITECTURA:**
A diferencia de los tutoriales clásicos que usan Bluetooth 2.0 (HC-05/HC-06), este proyecto fue migrado exitosamente a **Bluetooth Low Energy (BLE)** para soportar módulos modernos como el **HM-10, AT-09, MLT-BT05 y clones JDY**.

---

## 🛠️ Hardware Requerido
1.  **Arduino** (Uno, Nano o Mega).
2.  **Módulo Bluetooth BLE** (HM-10, AT-09 o similar).
    * *Ojo: No funciona con HC-06 clásicos.*
3.  **LED + Resistencia** (220Ω o 330Ω).
4.  Cables de conexión (Jumper Wires).

### 🔌 Diagrama de Conexión (Arduino)
* **VCC** -> 5V (o 3.3V según el módulo).
* **GND** -> GND.
* **TX del Módulo** -> Pin **10** Arduino (RX Software).
* **RX del Módulo** -> Pin **11** Arduino (TX Software).
* **LED Anodo (+)** -> Pin **2** Arduino.

> **Tip de Oro:** Si conecta pero no prende el LED, **invierte los cables RX y TX**.

---

## 💻 Software & Configuración

### 1. App Android (Kotlin)
* **Entorno:** Android Studio Koala/Jellyfish.
* **UI:** Jetpack Compose (Material Design 3).
* **Lógica de Conexión:** `BluetoothGatt` (No Sockets).
* **Permisos Clave:**
    * `BLUETOOTH_SCAN` y `BLUETOOTH_CONNECT` (Android 12+).
    * `ACCESS_FINE_LOCATION` (Obligatorio para escanear BLE).

### 2. Las "Llaves Maestras" (UUIDs)
El proyecto funciona porque apunta específicamente a los servicios estándar de los módulos chinos BLE:
* **Service UUID:** `0000FFE0-0000-1000-8000-00805F9B34FB`
* **Characteristic UUID (Write):** `0000FFE1-0000-1000-8000-00805F9B34FB`

### 3. Código Arduino
Usa la librería `SoftwareSerial` para dejar libre el puerto USB para depuración. Escucha el puerto 10/11 y activa el Pin 2.

---

## 🚀 Cómo Usar la App

1.  **Encender GPS:** En el celular, activa la ubicación (Requisito de Google para escanear Bluetooth).
2.  **Login:**
    * Usuario: *(Cualquiera)*
    * Contraseña: `1234`
3.  **Escanear:** Toca "ESCANEAR BLE". Aparecerán dispositivos como `HMSoft`, `AT-09`, `JDY` o `Null`.
4.  **Conectar:** Toca el dispositivo. Espera el mensaje "Conectado (HM-10)".
5.  **Controlar:**
    * Botón **ENCENDER** -> Envía cadena `"1"`.
    * Botón **APAGAR** -> Envía cadena `"0"`.

---

## 🆘 Solución de Problemas (Troubleshooting)

| Síntoma | Causa Probable | Solución |
| :--- | :--- | :--- |
| **No encuentra dispositivos** | Falta permiso de ubicación o GPS apagado. | Prende el GPS y acepta el permiso "Preciso". |
| **App se cierra al abrir** | Faltan permisos en el Manifest. | Verifica los permisos `BLUETOOTH_SCAN` en `AndroidManifest.xml`. |
| **Dice "Conectado" pero el LED no prende** | Cables Arduino invertidos. | Cambia el cable del Pin 10 al 11 y viceversa. |
| **Comentarios del código no se ven** | El chat me troleó. | Revisa el XML en modo texto plano ;) |

---

## 📝 Historial de Cambios
* **v1.0:** Intento fallido con Bluetooth Clásico (Sockets).
* **v2.0:** Migración a BLE. Detección automática de UUIDs.
* **v3.0 (Final):** Implementación de UUIDs fijos (`FFE0`/`FFE1`) y documentación técnica completa en el Manifest para aprobación académica.

---
*"Si funciona, no lo toques."*
