# FreeShow Presenter - Contexto Técnico del Proyecto

## Resumen del Proyecto
Desarrollar una app Android nativa que funcione como **presentador remoto** para FreeShow, permitiendo al predicador ver en tiempo real lo que se proyecta a la congregación y controlar las diapositivas (siguiente/anterior) desde su tablet.

## Problema que Resuelve
FreeShow tiene una app oficial que separa las funcionalidades en pantallas diferentes:
- Vista de OutputShow (lo que ve la congregación) en una pantalla
- Controles (siguiente/anterior) en otra pantalla separada

**Necesitamos**: Una app que integre ambas funcionalidades en **una sola pantalla**.

## Infraestructura de Red
- **Computadora con FreeShow**: Conectada por cable ethernet (Cat 6) al router
- **Tablet Android**: A ~6 metros del router, WiFi 5GHz
- **Versión Android**: 9.0 (API Level 28)
- La IP de la computadora será configurable por el usuario vía input

## Arquitectura de FreeShow

### Puertos Disponibles
- **5505**: API WebSocket/REST (para comandos: next_slide, previous_slide, get_output, etc.)
- **5510**: RemoteShow (interfaz web de control remoto)
- **5513**: OutputShow (streaming live de la pantalla de salida)

### API REST de FreeShow
**Base URL**: `http://{IP}:5505`

**Método**: POST (siempre)

**Formato del body**:
```json
{
  "action": "NOMBRE_DE_LA_ACCION",
  "parametros": "opcionales"
}
```

#### Acciones Principales para la App

**1. Siguiente diapositiva**
```json
POST http://{IP}:5505
{
  "action": "next_slide"
}
```

**2. Diapositiva anterior**
```json
POST http://{IP}:5505
{
  "action": "previous_slide"
}
```

**3. Obtener información del output actual** (opcional, útil para debugging)
```json
POST http://{IP}:5505
{
  "action": "get_output"
}
```

La respuesta de `get_output` retorna un JSON con:
- `slide.tempItems[]` - El contenido de texto de la diapositiva
- `background.path` - Ruta local del archivo de imagen de fondo
- `previousSlides` y `nextSlides` - Diapositivas anterior/siguiente

## Arquitectura de la App Android

### Stack Tecnológico
- **Lenguaje**: Kotlin
- **UI**: Jetpack Compose (Material 3)
- **Versión Mínima**: Android 9.0 (API 28)
- **Tema**: Modo claro (Light theme)
- **Networking**: OkHttp para las llamadas REST

### Componentes Principales

#### 1. MainActivity (Pantalla Principal)
**Composable**: `MainScreen()`

**Estructura de la UI**:
```
┌─────────────────────────────────┐
│        TopAppBar                │
├─────────────────────────────────┤
│                                 │
│                                 │
│      AndroidView + WebView      │
│    (OutputShow - 5513)          │
│                                 │
│                                 │
├─────────────────────────────────┤
│   [◀ Anterior]  [Siguiente ▶]  │
└─────────────────────────────────┘
```

**Funcionalidades**:
- `AndroidView` que envuelve un WebView tradicional cargando `http://{IP}:5513`
- Dos botones grandes en la parte inferior: Anterior y Siguiente
- Botón de configuración en el TopAppBar (ícono de engranaje)

**Estructura de Compose**:
```kotlin
@Composable
fun MainScreen(
    serverIp: String,
    onSettingsClick: () -> Unit
) {
    val context = LocalContext.current
    val webViewState = remember { mutableStateOf<WebView?>(null) }
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("FreeShow Presenter") },
                actions = {
                    IconButton(onClick = onSettingsClick) {
                        Icon(Icons.Default.Settings, "Configuración")
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // WebView envuelto en AndroidView
            AndroidView(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                factory = { context ->
                    WebView(context).apply {
                        settings.apply {
                            javaScriptEnabled = true
                            cacheMode = WebSettings.LOAD_CACHE_ELSE_NETWORK
                            setAppCacheEnabled(true)
                            domStorageEnabled = true
                            loadWithOverviewMode = true
                            useWideViewPort = true
                        }
                        loadUrl("http://$serverIp:5513")
                        webViewState.value = this
                    }
                }
            )
            
            // Botones de control
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                Button(
                    onClick = { /* previous slide */ },
                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                ) {
                    Icon(Icons.Default.ArrowBack, null)
                    Spacer(Modifier.width(8.dp))
                    Text("Anterior")
                }
                
                Button(
                    onClick = { /* next slide */ },
                    modifier = Modifier.weight(1f).padding(start = 8.dp)
                ) {
                    Text("Siguiente")
                    Spacer(Modifier.width(8.dp))
                    Icon(Icons.Default.ArrowForward, null)
                }
            }
        }
    }
}
```

**Configuración del WebView** (dentro de AndroidView factory):
```kotlin
WebView(context).apply {
    settings.apply {
        // Habilitar JavaScript (OutputShow lo necesita)
        javaScriptEnabled = true
        
        // Cache agresivo para reducir lag
        cacheMode = WebSettings.LOAD_CACHE_ELSE_NETWORK
        setAppCacheEnabled(true)
        
        // Configuraciones necesarias
        domStorageEnabled = true
        databaseEnabled = false
        saveFormData = false
        savePassword = false
        
        // Optimizaciones
        loadWithOverviewMode = true
        useWideViewPort = true
        builtInZoomControls = false
        displayZoomControls = false
    }
    loadUrl("http://$serverIp:5513")
}
```

#### 2. SettingsScreen (Pantalla de Configuración)
**Composable**: `SettingsScreen()`

**Campos**:
- TextField para ingresar IP de la computadora (ejemplo: `192.168.1.138`)
- Botón "Guardar"
- Botón "Probar Conexión" (opcional pero recomendado)

**Estructura de Compose**:
```kotlin
@Composable
fun SettingsScreen(
    currentIp: String,
    onSaveClick: (String) -> Unit,
    onBackClick: () -> Unit
) {
    var ipAddress by remember { mutableStateOf(currentIp) }
    var isTestingConnection by remember { mutableStateOf(false) }
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Configuración") },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.Default.ArrowBack, "Volver")
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Dirección IP del servidor FreeShow",
                style = MaterialTheme.typography.titleMedium
            )
            
            OutlinedTextField(
                value = ipAddress,
                onValueChange = { ipAddress = it },
                label = { Text("IP del servidor") },
                placeholder = { Text("192.168.1.138") },
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number
                )
            )
            
            Button(
                onClick = { onSaveClick(ipAddress) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Guardar")
            }
            
            OutlinedButton(
                onClick = { /* test connection */ },
                modifier = Modifier.fillMaxWidth(),
                enabled = !isTestingConnection
            ) {
                if (isTestingConnection) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text("Probar Conexión")
            }
        }
    }
}
```

**Almacenamiento**:
- Usar `SharedPreferences` para guardar la IP del usuario (puede ser a través de DataStore en Compose pero SharedPreferences es más simple para empezar)

```kotlin
// Guardar
val prefs = context.getSharedPreferences("FreeShowPrefs", Context.MODE_PRIVATE)
prefs.edit().putString("server_ip", ipAddress).apply()

// Leer
val ip = prefs.getString("server_ip", "192.168.1.138") ?: "192.168.1.138"
```

#### 3. FreeShowApiClient (Clase para llamadas a la API)
**Responsabilidad**: Encapsular todas las llamadas HTTP a la API de FreeShow

**Métodos principales**:
```kotlin
class FreeShowApiClient(private val serverIp: String) {
    private val client = OkHttpClient()
    private val baseUrl = "http://$serverIp:5505"
    
    fun nextSlide(callback: (Boolean) -> Unit)
    fun previousSlide(callback: (Boolean) -> Unit)
    fun testConnection(callback: (Boolean) -> Unit)
}
```

**Ejemplo de implementación**:
```kotlin
fun nextSlide(callback: (Boolean) -> Unit) {
    val json = JSONObject().apply {
        put("action", "next_slide")
    }
    
    val request = Request.Builder()
        .url(baseUrl)
        .post(json.toString().toRequestBody("application/json".toMediaType()))
        .build()
    
    client.newCall(request).enqueue(object : Callback {
        override fun onFailure(call: Call, e: IOException) {
            callback(false)
        }
        
        override fun onResponse(call: Call, response: Response) {
            callback(response.isSuccessful)
        }
    })
}
```

### Flujo de Uso de la App

1. Usuario abre la app por primera vez → va directo a SettingsActivity
2. Ingresa la IP de la computadora (ej: `192.168.1.138`) y guarda
3. Al volver a MainActivity:
   - WebView carga `http://192.168.1.138:5513`
   - Botones quedan habilitados
4. Usuario presiona "Siguiente" → llamada POST a `http://192.168.1.138:5505` con `{"action": "next_slide"}`
5. La diapositiva cambia en FreeShow y el WebView refleja el cambio automáticamente

## Pruebas Realizadas en Postman

### Comandos que Funcionan Correctamente
✅ `next_slide` - Avanza a la siguiente diapositiva
✅ `previous_slide` - Retrocede a la diapositiva anterior
✅ `get_output` - Retorna JSON con info de la diapositiva actual

### OutputShow Streaming
✅ URL `http://192.168.1.138:5513` retorna streaming live del output
✅ Funciona en browser de Android (probado)
✅ Performance mejoró significativamente al acercarse al router WiFi

## Consideraciones Importantes

### Performance
- El lag observado inicialmente era por distancia al router, no por la implementación
- Con cable ethernet en la computadora + WiFi 5GHz a 6 metros, no debería haber lag perceptible
- Si en el futuro hay problemas de latencia, considerar repetidor WiFi

### Permisos de Android
La app necesita permiso de INTERNET en `AndroidManifest.xml`:
```xml
<uses-permission android:name="android.permission.INTERNET" />
```

### Manejo de Errores
- Si no se puede conectar al servidor, mostrar Toast o Snackbar con mensaje claro
- Deshabilitar botones si la IP no está configurada
- Opción de "Probar Conexión" en Settings para validar que FreeShow esté accesible

### Posibles Mejoras Futuras (Fuera de Scope Inicial)
- Modo landscape para mejor visualización
- Indicador de conexión activa (punto verde/rojo)
- Vibración al presionar botones para feedback táctil
- Shortcuts de Android para siguiente/anterior sin abrir la app
- Soporte para gestos de swipe (swipe derecha = siguiente, izquierda = anterior)

## Archivos del Proyecto Android

### Estructura Mínima (Compose)
```
app/
├── src/main/
│   ├── java/com/adapocalipsis/freeshowpresenter/
│   │   ├── MainActivity.kt
│   │   ├── screens/
│   │   │   ├── MainScreen.kt
│   │   │   └── SettingsScreen.kt
│   │   ├── api/
│   │   │   └── FreeShowApiClient.kt
│   │   └── ui/theme/
│   │       ├── Color.kt
│   │       ├── Theme.kt
│   │       └── Type.kt
│   ├── res/
│   │   ├── values/
│   │   │   └── strings.xml
│   │   └── drawable/
│   └── AndroidManifest.xml
└── build.gradle
```

**Nota sobre Compose**: No hay carpeta `layout/` porque los layouts se definen en código Kotlin usando Composables.

### Dependencias (build.gradle - nivel app)
```gradle
dependencies {
    // Core Android
    implementation 'androidx.core:core-ktx:1.12.0'
    implementation 'androidx.lifecycle:lifecycle-runtime-ktx:2.6.2'
    implementation 'androidx.activity:activity-compose:1.8.2'
    
    // Compose BOM (Bill of Materials)
    implementation platform('androidx.compose:compose-bom:2023.10.01')
    implementation 'androidx.compose.ui:ui'
    implementation 'androidx.compose.ui:ui-graphics'
    implementation 'androidx.compose.ui:ui-tooling-preview'
    implementation 'androidx.compose.material3:material3'
    
    // Navigation Compose
    implementation 'androidx.navigation:navigation-compose:2.7.6'
    
    // Networking
    implementation 'com.squareup.okhttp3:okhttp:4.11.0'
    
    // Debug tools
    debugImplementation 'androidx.compose.ui:ui-tooling'
    debugImplementation 'androidx.compose.ui:ui-test-manifest'
}
```

**Nota**: Las dependencias de Compose ya vienen incluidas si creaste el proyecto con template Compose, pero esta es la lista completa por referencia.

## Recursos de Referencia

### Documentación de FreeShow
- **API Docs**: https://freeshow.app/api
- **GitHub**: https://github.com/ChurchApps/FreeShow
- **Docs de Conexión Remota**: https://freeshow.app/docs/connecting

### Endpoints Probados
- API REST: `http://192.168.1.138:5505` (POST)
- OutputShow: `http://192.168.1.138:5513` (GET/WebView)
- RemoteShow: `http://192.168.1.138:5510` (no usado en esta app)

## Notas de Desarrollo

### Navegación en Compose
La app usará Navigation Compose para navegar entre MainScreen y SettingsScreen:

```kotlin
@Composable
fun FreeShowApp() {
    val navController = rememberNavController()
    val context = LocalContext.current
    val prefs = context.getSharedPreferences("FreeShowPrefs", Context.MODE_PRIVATE)
    val serverIp = prefs.getString("server_ip", "192.168.1.138") ?: "192.168.1.138"
    
    NavHost(navController = navController, startDestination = "main") {
        composable("main") {
            MainScreen(
                serverIp = serverIp,
                onSettingsClick = { navController.navigate("settings") }
            )
        }
        composable("settings") {
            SettingsScreen(
                currentIp = serverIp,
                onSaveClick = { newIp ->
                    prefs.edit().putString("server_ip", newIp).apply()
                    navController.popBackStack()
                },
                onBackClick = { navController.popBackStack() }
            )
        }
    }
}
```

### Por Qué Usamos OutputShow y No Otras Opciones
1. **get_slide_thumbnail**: Requiere showId y solo retorna texto, no incluye background de imagen
2. **Renderizar desde get_output**: Requeriría servidor extra en la computadora para servir las imágenes
3. **OutputShow (5513)**: Streaming completo, pixel-perfect de lo que ve la congregación, sin necesidad de servidor extra

### Comportamiento Esperado
- Al presionar "Siguiente" o "Anterior", la respuesta de la API es casi instantánea (< 100ms en red local)
- El WebView refleja el cambio automáticamente porque está viendo el streaming live
- No hay sincronización manual necesaria entre los controles y la vista previa

---

**Última actualización**: Febrero 2026
**Desarrollador**: Jaasiel Guerra
**Iglesia**: Asamblea de Dios Apocalipsis, Guatemala
