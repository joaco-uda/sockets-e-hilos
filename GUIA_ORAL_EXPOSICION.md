# Guía Oral para la Exposición

Este archivo está pensado como apoyo para hablar del código de forma natural, no para leerlo textual. La idea es que cada integrante explique una parte, demuestre que entiende qué hace el programa y además sume algunos comentarios técnicos que den valor.

## Apertura breve

Podrían abrir así:

“Nuestro trabajo implementa un sistema cliente-servidor en Java usando sockets. La parte importante de esta segunda etapa es que el servidor ya no atiende un solo cliente, sino que usa hilos para manejar varios clientes al mismo tiempo. Además, agregamos comandos, mensajería privada y grupal, nombres únicos de usuario y un log de todo lo que ocurre.”

## Persona 1: estructura general y servidor

### Qué decir

“El programa está todo dentro de la clase `App`. Desde el `main`, según el argumento recibido, se ejecuta en modo servidor o en modo cliente. Eso nos permite trabajar con un solo archivo pero con dos comportamientos distintos.”

“En `iniciarServidor()` se crea un `ServerSocket` en el puerto `5001`. El servidor queda en un ciclo infinito esperando conexiones. Cada vez que entra un cliente, se hace `accept()` y se crea un `ClientHandler`, que es un hilo nuevo.”

“Eso es justamente lo que cumple la consigna de hilos: cada cliente se atiende en paralelo, no uno por vez.”

### Tip para sumar puntos

Mencionen esta idea:

“Si no usáramos hilos, el servidor quedaría ocupado atendiendo a un solo cliente y los demás tendrían que esperar. Con hilos logramos concurrencia.”

### Frase técnica útil

“El `ServerSocket` escucha conexiones, pero el trabajo real con cada cliente se delega a un hilo independiente.”

## Persona 2: cliente, `ClientHandler` y usuarios

### Qué decir

“Del lado del cliente, `iniciarCliente()` crea el socket, arma los canales de entrada y salida y pide un nombre de usuario. Ese nombre se le manda al servidor apenas se conecta.”

“Después el cliente crea un hilo receptor que se dedica a escuchar mensajes del servidor. Mientras tanto, el hilo principal sigue leyendo lo que escribe el usuario. Eso permite enviar y recibir mensajes casi al mismo tiempo.”

“En el servidor, cada cliente conectado queda representado por un objeto `ClientHandler`. Esa clase extiende `Thread`, así que cada instancia corre por separado.”

“Dentro del método `run()` se registra el nombre del usuario, se le asigna uno único si hace falta, se le manda el menú de ayuda y después se entra en un bucle que procesa todo lo que ese cliente vaya enviando.”

### Tip para sumar puntos

Aclaren por qué usaron `ConcurrentHashMap`:

“Como varios hilos acceden a la lista de clientes al mismo tiempo, usamos una estructura segura para concurrencia. Eso evita problemas si un cliente entra o sale mientras otro está enviando mensajes.”

### Frase técnica útil

“Cada `ClientHandler` encapsula el estado de un cliente: su socket, su entrada, su salida y su nombre de usuario.”

## Persona 3: comandos, mensajes y evaluador matemático

### Qué decir

“La lógica de lo que escribe cada cliente se resuelve en `procesarComando()`. Ahí el servidor interpreta comandos como `*HELP`, `*TIME`, `*LIST`, `*RESOLVE`, `*ALL` o mensajes privados con `*usuario mensaje`.”

“Para mandar mensajes a todos usamos un broadcast, recorriendo todos los clientes conectados. Para mensajes privados primero buscamos al destinatario y validamos que exista.”

“También agregamos control de errores. Por ejemplo, si el usuario destinatario no existe, el servidor no se rompe: avisa el error y sigue funcionando.”

“Además, el servidor registra en consola todo lo que recibe, con fecha y hora. Eso cumple la parte de la consigna del log.”

“El comando `*RESOLVE` usa un parser matemático hecho a mano. Ese parser separa suma y resta, multiplicación y división, y también paréntesis, respetando la prioridad de operaciones.”

### Tip para sumar puntos

Digan esto cuando expliquen el parser:

“No resolvimos la cuenta de forma improvisada ni usando algo externo. Implementamos una lógica que analiza la expresión por niveles, como se hace en un intérprete simple.”

### Frase técnica útil

“`parseExpression`, `parseTerm` y `parseFactor` están separados para respetar precedencia de operadores.”

## Comentarios que suman durante preguntas

Si les preguntan por decisiones de diseño, pueden responder:

- “Preferimos mantener todo en un archivo para no hacer una refactorización más grande de la necesaria para esta entrega.”
- “La parte crítica era cumplir concurrencia real con un hilo por cliente.”
- “El servidor centraliza la lógica y los clientes solo envían comandos y muestran respuestas.”
- “Intentamos que los errores no corten la ejecución del servidor, sino que se informen al usuario.”

## Cierre sugerido

Pueden cerrar así:

“En resumen, el programa cumple la consigna porque usa sockets, agrega hilos para atender múltiples clientes en simultáneo, implementa comandos útiles, mensajería entre usuarios, nombres únicos y un registro de actividad en consola.”

## Recomendación para exponer bien

- No lean el código línea por línea.
- Expliquen primero la idea general y después los bloques importantes.
- Cuando nombren un método, digan enseguida para qué sirve.
- Repitan la idea central: ‘un hilo por cliente’.
- Si muestran el programa funcionando, hagan una prueba con dos clientes y un mensaje privado o un `*ALL`, porque eso hace visible la concurrencia.
