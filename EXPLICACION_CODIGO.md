# Explicación del Código para Exposición

Este archivo resume el funcionamiento completo de [App.java](C:\Users\joaqu\Desktop\code\UDA\3er año\Primer Semestre\Programación Avanzada\Ejercicio Sockets e hilos\src\App.java) por bloques, con una división pensada para que expongan 3 personas.

## Idea general del programa

El proyecto implementa un sistema cliente-servidor con sockets en Java. El servidor escucha conexiones en el puerto `5001` y puede atender varios clientes al mismo tiempo gracias al uso de hilos. Cada cliente elige un nombre de usuario, puede consultar comandos al servidor, pedir fecha y hora, resolver expresiones matemáticas, ver quiénes están conectados y enviar mensajes privados o grupales.

## Reparto sugerido para 3 personas

## Persona 1: Estructura general, `main` y arranque del servidor

### 1. Imports
Al principio se importan las clases necesarias:

- `java.net.*` para sockets y comunicación de red.
- `java.io.*` para entrada y salida de datos.
- `java.util.*` para colecciones, scanner y utilidades.
- `java.time.*` para mostrar fecha y hora.
- `ConcurrentHashMap` para guardar clientes conectados de forma segura entre varios hilos.

### 2. Constantes y variables globales
En la clase `App` se definen:

- `PUERTO = 5001`: puerto donde escucha el servidor.
- `HOST = "localhost"`: dirección usada por el cliente para conectarse localmente.
- `FORMATO_FECHA`: formato para mostrar fecha y hora.
- `CLIENTES`: mapa compartido donde se guardan los clientes conectados.

Esto permite que todo el programa trabaje con la misma configuración.

### 3. Método `main`
El método `main` revisa los argumentos recibidos al ejecutar el programa.

- Si no se pasa nada, muestra cómo usarlo.
- Si se escribe `servidor`, llama a `iniciarServidor()`.
- Si se escribe `cliente`, llama a `iniciarCliente()`.

Eso permite usar un solo archivo para los dos modos.

### 4. Método `iniciarServidor()`
Este bloque crea un `ServerSocket` en el puerto definido y deja al servidor esperando conexiones.

El punto importante es este:

- cada vez que entra un cliente con `accept()`,
- se crea un `new ClientHandler(socketCliente).start();`

Eso significa que por cada cliente nuevo se crea un hilo independiente. Gracias a eso el servidor puede atender varios clientes al mismo tiempo sin quedarse bloqueado con uno solo.

### 5. Idea clave para explicar
La parte más importante de esta sección es remarcar que el servidor ya no atiende a un único cliente, sino que delega cada conexión a un hilo distinto, cumpliendo con la consigna de “sockets con hilos”.

## Persona 2: Cliente, clase `ClientHandler` y manejo de usuarios

### 6. Método `iniciarCliente()`
Este método conecta al cliente con el servidor usando:

- `Socket`
- `BufferedReader`
- `PrintWriter`
- `Scanner`

Primero pide el nombre de usuario y se lo manda al servidor.

Después crea un hilo llamado `receptor`. Ese hilo se encarga de leer continuamente las respuestas del servidor y mostrarlas en pantalla. Mientras tanto, el hilo principal del cliente sigue permitiendo que el usuario escriba mensajes.

Este diseño evita que el cliente quede bloqueado esperando mensajes mientras el usuario intenta escribir.

### 7. Clase interna `ClientHandler`
`ClientHandler` extiende `Thread`, o sea que cada objeto de esta clase es un hilo.

Su función es representar a un cliente conectado dentro del servidor. Cada `ClientHandler` guarda:

- el `Socket` del cliente,
- la entrada (`BufferedReader`),
- la salida (`PrintWriter`),
- el nombre de usuario asignado.

### 8. Método `run()`
El método `run()` es el corazón del hilo del servidor.

Hace lo siguiente:

1. Abre los flujos de entrada y salida.
2. Lee el nombre solicitado por el cliente.
3. Le asigna un nombre único con `registrarNombreUnico()`.
4. Le manda un mensaje de bienvenida y la ayuda de comandos.
5. Informa al resto que ese usuario entró.
6. Entra en un `while` que escucha mensajes hasta que el cliente se desconecte.

Cada mensaje recibido se registra en consola con `log(...)`, como pide la consigna.

### 9. Nombres únicos
El método `registrarNombreUnico()` evita que dos clientes tengan el mismo nombre.

Si el nombre ya existe:

- prueba con `Cliente2`, `Cliente3`, etc.
- cuando encuentra uno libre, lo registra en `CLIENTES`.

Así se cumple la parte de la consigna donde el servidor debe nombrar clientes únicos e informar si tuvo que modificar el nombre.

### 10. Desconexión
Cuando un cliente sale o hay error:

- se elimina del mapa `CLIENTES`,
- se registra el evento en consola,
- se avisa al resto,
- se cierra el socket.

Esto evita dejar clientes “fantasma” conectados.

## Persona 3: Comandos, mensajería, utilidades y evaluador matemático

### 11. Método `procesarComando(String mensaje)`
Este método interpreta lo que escribe el cliente.

Los comandos implementados son:

- `*HELP`: muestra ayuda.
- `*TIME` o `*DATE`: devuelve fecha y hora.
- `*LIST`: lista usuarios conectados.
- `*RESOLVE "expresión"`: resuelve una cuenta matemática.
- `*ALL "mensaje"`: manda un mensaje a todos.
- `*usuario "mensaje"`: manda un mensaje privado.
- `SALIR`: cierra la conexión.

Si el comando no existe, el servidor responde con un mensaje de error.

### 12. Mensajes a todos y mensajes privados
Para la mensajería grupal se usa `broadcastUsuario(...)`.

Ese método recorre todos los clientes conectados y envía el mensaje a todos menos al remitente.

Para avisos generales del sistema se usa `broadcastSistema(...)`, por ejemplo cuando alguien entra o sale del chat.

Para mensajes privados se usa `enviarPrivado(...)`, que:

- extrae el nombre destino,
- busca ese usuario con `buscarCliente(...)`,
- verifica que exista,
- y le envía el mensaje solo a ese cliente.

Si el usuario no existe, el servidor lo informa sin romper el programa.

### 13. Listado y utilidades
El método `listarClientes()` arma una lista ordenada de nombres conectados.

`menuAyuda()` devuelve el texto con todos los comandos disponibles.

`limpiarTextoMensaje()` saca comillas y espacios sobrantes.

`ahora()` y `log()` sirven para registrar en consola cada evento con fecha y hora.

### 14. Método `evaluarMatematica()`
Este bloque implementa un parser matemático manual.

No usa librerías externas. Analiza el texto carácter por carácter y separa la cuenta en niveles:

- `parseExpression()` maneja suma y resta.
- `parseTerm()` maneja multiplicación y división.
- `parseFactor()` maneja números, signos y paréntesis.

Eso permite respetar la prioridad de operaciones. Por ejemplo, en `2+3*4`, primero resuelve `3*4` y después suma `2`.

### 15. Cierre para la exposición
La idea final para remarcar es esta:

- el servidor atiende múltiples clientes usando hilos,
- cada cliente puede interactuar con el servidor de forma concurrente,
- hay control de usuarios únicos,
- hay comandos útiles,
- hay mensajería privada y grupal,
- y además todo queda registrado en consola.

## Guion corto de exposición

Una forma simple de dividir la presentación es:

1. Persona 1 explica la arquitectura general, el `main` y cómo el servidor crea un hilo por cliente.
2. Persona 2 explica cómo funciona el cliente y cómo `ClientHandler` administra cada conexión.
3. Persona 3 explica los comandos, la mensajería y el evaluador matemático.

Así la exposición queda ordenada: primero la estructura, después la concurrencia, y al final las funcionalidades.
