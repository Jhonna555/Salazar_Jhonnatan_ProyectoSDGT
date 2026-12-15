
# Sistema Distribuido de Gestión de Tareas (SDGT)

## Universidad Internacional del Ecuador (UIDE)

| Información | Detalle |
|---|---|
| Carrera | Ingeniería en Software - Modalidad En Línea |
| Asignatura | Principios de Sistemas de Software Distribuido |
| Actividad | Evaluación en Contacto con el Docente - Proyecto Final |
| Estudiante | Salazar Cadena Jhonnatan Francisco |
| Docente | López Vasco Flavio Eduardo |
| Proyecto | Sistema Distribuido de Gestión de Tareas (SDGT) |
| Versión | 1.0.0 |
| Año | 2026 |

---

## Tabla de contenido

1. [Descripción general](#1-descripción-general)
2. [Objetivos](#2-objetivos)
3. [Tecnologías utilizadas](#3-tecnologías-utilizadas)
4. [Arquitectura del sistema](#4-arquitectura-del-sistema)
5. [Estructura del proyecto](#5-estructura-del-proyecto)
6. [Requisitos previos](#6-requisitos-previos)
7. [Instalación y compilación](#7-instalación-y-compilación)
8. [Ejecución local sin Registry](#8-ejecución-local-sin-registry)
9. [Servicios implementados](#9-servicios-implementados)
10. [Guía de uso del cliente](#10-guía-de-uso-del-cliente)
11. [Modo automático](#11-modo-automático)
12. [Ejecución del sistema distribuido con Registry](#12-ejecución-del-sistema-distribuido-con-registry)
13. [Descubrimiento dinámico de servicios](#13-descubrimiento-dinámico-de-servicios)
14. [Balanceo de carga Round-Robin](#14-balanceo-de-carga-round-robin)
15. [Almacenamiento compartido](#15-almacenamiento-compartido)
16. [Tolerancia a fallos](#16-tolerancia-a-fallos)
17. [Parámetros de configuración](#17-parámetros-de-configuración)
18. [Resultados obtenidos](#18-resultados-obtenidos)
19. [Cumplimiento de los requisitos](#19-cumplimiento-de-los-requisitos)
20. [Limitaciones y mejoras futuras](#20-limitaciones-y-mejoras-futuras)
21. [Solución de problemas](#21-solución-de-problemas)
22. [Screencast](#22-screencast)
23. [Repositorio GitHub](#23-repositorio-github)
24. [Conclusiones](#24-conclusiones)
25. [Autor](#25-autor)

---

## 1. Descripción general

El Sistema Distribuido de Gestión de Tareas (SDGT) es una aplicación desarrollada en Java que utiliza gRPC y Protocol Buffers para establecer comunicación entre múltiples componentes de software mediante llamadas a procedimientos remotos (RPC).

El proyecto toma como punto de partida el código proporcionado por el docente, denominado `gRPC_smallFix`, ampliando sus funcionalidades originales e incorporando nuevos servicios, descubrimiento dinámico de nodos, balanceo de carga, mecanismos de tolerancia a fallos y almacenamiento compartido de tareas.

El sistema permite ejecutar múltiples instancias independientes del servidor, registrarlas en un Registry centralizado y acceder a sus funcionalidades mediante una aplicación cliente interactiva.

Además, incorpora un modo automático que facilita la comprobación de los servicios implementados mediante casos de prueba predefinidos.

El proyecto fue desarrollado y probado localmente en Windows 11, utilizando diferentes procesos y puertos de comunicación TCP.

---

## 2. Objetivos

### Objetivo general

Desarrollar un sistema distribuido funcional para la gestión de tareas mediante gRPC, incorporando múltiples nodos de servicio, descubrimiento dinámico, balanceo de carga y mecanismos básicos de tolerancia a fallos.

### Objetivos específicos

- Comprender y adaptar el código base proporcionado por el docente.
- Mantener la compatibilidad con los contratos Protocol Buffers originales.
- Implementar dos servicios adicionales definidos en los archivos `.proto` proporcionados.
- Diseñar e implementar un servicio propio denominado TaskManager.
- Desarrollar una interfaz de usuario interactiva mediante terminal.
- Incorporar un modo automático para comprobar los servicios implementados.
- Registrar múltiples nodos de servicio mediante Registry.
- Implementar el descubrimiento dinámico de servicios.
- Distribuir solicitudes mediante el algoritmo Round-Robin.
- Incorporar mecanismos de detección de fallos y reintentos seguros.
- Mantener la consistencia de las tareas mediante almacenamiento compartido.
- Documentar el funcionamiento y los resultados del sistema.

---

## 3. Tecnologías utilizadas

| Tecnología | Versión o descripción |
|---|---|
| Lenguaje de programación | Java |
| JDK utilizado durante el desarrollo | Java 24.0.1 |
| Compatibilidad de compilación | Java 21 |
| Gradle | 8.14.7 |
| gRPC Java | 1.33.1 |
| Protocol Buffers | 3.13.0 |
| Plugin Gradle Protobuf | 0.9.4 |
| JSON | 20200518 |
| Sistema operativo | Windows 11 |
| Entorno de desarrollo | Visual Studio Code |
| Control de versiones | Git |
| Repositorio | GitHub |
| Comunicación | TCP/IP y gRPC |
| Almacenamiento | Archivo persistente y servicio gRPC compartido |

Las dependencias necesarias se encuentran configuradas en el archivo `build.gradle`.

No es necesario instalar una base de datos externa, Docker, Kubernetes ni servidores de aplicaciones adicionales.

---

## 4. Arquitectura del sistema

El sistema está compuesto por los siguientes componentes:

### Registry Service

Servicio centralizado responsable de mantener información sobre los nodos registrados y los servicios que proporciona cada uno.

Permite que el cliente descubra dinámicamente los servicios disponibles sin necesidad de conocer previamente la dirección de todos los servidores.

### TaskServer Nodes

Son instancias independientes del servidor gRPC que proporcionan los servicios implementados.

Cada nodo puede ejecutarse utilizando un puerto diferente y registrarse automáticamente en Registry.

### Client Application

Aplicación de terminal que permite:

- Ejecutar servicios directamente.
- Consultar los servicios registrados.
- Seleccionar manualmente un nodo.
- Distribuir solicitudes automáticamente.
- Ejecutar pruebas automáticas.
- Gestionar errores de comunicación.
- Reintentar operaciones seguras en nodos alternativos.

### Almacenamiento compartido

Componente adicional que centraliza los datos de TaskManager y permite que los distintos nodos consulten y modifiquen las mismas tareas mediante gRPC.

### Diagrama de arquitectura

```mermaid
flowchart TD
    C[Cliente SDGT]
    R[Registry - Puerto 9002]
    B[Round-Robin y Failover]

    N1[NodoSDGT1 - Puerto 8000]
    N2[NodoSDGT2 - Puerto 8001]
    N3[NodoSDGT3 - Puerto 8002]

    A[AlmacenSDGT - Puerto 8100]
    F[(Archivo tasks.bin)]

    C <-->|Descubrimiento| R
    C --> B

    N1 -. Registro .-> R
    N2 -. Registro .-> R
    N3 -. Registro .-> R

    B --> N1
    B --> N2
    B --> N3

    N1 <-->|gRPC| A
    N2 <-->|gRPC| A
    N3 <-->|gRPC| A

    A --> F
```

### Distribución de componentes

| Componente | Host | Puerto |
|---|---|---:|
| Registry | localhost | 9002 |
| AlmacenSDGT | localhost | 8100 |
| NodoSDGT1 | localhost | 8000 |
| NodoSDGT2 | localhost | 8001 |
| NodoSDGT3 | localhost | 8002 |
| Cliente SDGT | localhost | Dinámico |

Todos los componentes se ejecutan como procesos independientes dentro del entorno local.

---

## 5. Estructura del proyecto

```text
Salazar_Jhonnatan_ProyectoSDGT/
│
├── lib/
│   └── Registry.jar
│
├── src/
│   └── main/
│       ├── java/
│       │   ├── example/
│       │   │   └── grpcclient/
│       │   │       ├── DistributedClient.java
│       │   │       ├── EchoClient.java
│       │   │       ├── EchoImpl.java
│       │   │       ├── JokeImpl.java
│       │   │       ├── Node.java
│       │   │       ├── Register.java
│       │   │       ├── RegistryAnswerImpl.java
│       │   │       ├── RockPaperScissorsImpl.java
│       │   │       ├── RoundRobinBalancer.java
│       │   │       ├── TaskManagerImpl.java
│       │   │       ├── TaskRepository.java
│       │   │       └── TimerImpl.java
│       │   │
│       │   └── test/
│       │       ├── DiscoveryServers.java
│       │       ├── TestJson.java
│       │       └── TestProtobuf.java
│       │
│       └── proto/
│           ├── services/
│           │   ├── echomessage.proto
│           │   ├── hometowns.proto
│           │   ├── joke.proto
│           │   ├── registry.proto
│           │   ├── rockpaperscissors.proto
│           │   ├── taskmanager.proto
│           │   ├── timer.proto
│           │   └── weather.proto
│           ├── request.proto
│           └── response.proto
│
├── .gitignore
├── build.gradle
├── settings.gradle
└── README.md
```

Las clases Java correspondientes a Protocol Buffers y gRPC se generan automáticamente durante la compilación.

Los nueve archivos `.proto` originales se conservaron sin modificaciones. Se incorporó únicamente un nuevo archivo denominado `taskmanager.proto`.

---

## 6. Requisitos previos

Para ejecutar el proyecto se requiere:

- Java JDK 21 o una versión superior compatible.
- Gradle 8.14.7 o una versión compatible.
- Git, para clonar el repositorio.
- Conexión a Internet durante la primera compilación.
- Disponibilidad de los puertos TCP utilizados por los componentes.
- Una terminal de comandos, preferentemente PowerShell.

Para comprobar las herramientas instaladas:

```powershell
java -version
javac -version
gradle -v
git --version
```

No es obligatorio utilizar Visual Studio Code. El proyecto puede ejecutarse directamente desde una terminal que disponga de Java y Gradle.

---

## 7. Instalación y compilación

### 7.1. Clonar el repositorio

```powershell
git clone https://github.com/Jhonna555/Salazar_Jhonnatan_ProyectoSDGT.git
```

Ingresar a la carpeta del proyecto:

```powershell
cd Salazar_Jhonnatan_ProyectoSDGT
```

También es posible ejecutar el proyecto descomprimiendo directamente el archivo ZIP entregado.

### 7.2. Compilar el proyecto

```powershell
gradle clean build --console=plain
```

Durante la compilación, Gradle realizará:

- Descarga y resolución de dependencias.
- Generación de clases Protocol Buffers.
- Generación de clases gRPC.
- Compilación del código Java.
- Generación del archivo JAR.

Resultado esperado:

```text
BUILD SUCCESSFUL
```

La tarea `build` comprueba la compilación del proyecto. Las pruebas funcionales propias del sistema se ejecutan mediante el modo automático del cliente.

### 7.3. Generar nuevamente las clases gRPC

Si fuera necesario:

```powershell
gradle generateProto --console=plain
```

### 7.4. Consultar las tareas disponibles

```powershell
gradle tasks
```

---

## 8. Ejecución local sin Registry

Esta modalidad corresponde a la Tarea 1 del proyecto.

Permite ejecutar los servicios mediante una conexión directa entre el cliente y un nodo de servidor.

No requiere iniciar Registry ni el almacenamiento compartido.

### Inicio rápido

Abrir dos terminales independientes dentro de la carpeta raíz del proyecto.

### Terminal 1 - Servidor

Si se ejecutó anteriormente el modo distribuido, eliminar las variables de configuración del almacenamiento:

```powershell
Remove-Item Env:SDGT_STORAGE_TARGET -ErrorAction SilentlyContinue
Remove-Item Env:SDGT_STORAGE_FILE -ErrorAction SilentlyContinue
```

Ejecutar:

```powershell
gradle runNode
```

El servidor utilizará los valores predeterminados:

```text
Host: localhost
Puerto: 8000
Registry: Desactivado
```

Mantener esta terminal abierta.

### Terminal 2 - Cliente

```powershell
gradle runClient
```

El cliente se conectará automáticamente al servidor ubicado en `localhost:8000`.

También es posible desactivar Registry explícitamente:

```powershell
gradle runNode "-PregOn=false"
```

```powershell
gradle runClient "-PregOn=false"
```

No es necesario modificar los archivos de configuración ni introducir manualmente las direcciones del servidor.

---

## 9. Servicios implementados

El sistema incorpora cinco servicios funcionales.

| Servicio | Procedencia | Operaciones |
|---|---|---|
| Echo | Código base | parrot |
| Joke | Código base | getJoke, setJoke |
| RockPaperScissors | Tarea 1 | play, leaderboard |
| Timer | Tarea 1 | start, check, close, list |
| TaskManager | Tarea 2 - Servicio propio | createTask, listTasks, completeTask |

En total, se encuentran disponibles doce operaciones RPC funcionales, además de las operaciones internas de Registry.

### 9.1. Servicio Echo

Permite enviar un mensaje de texto al servidor y recibir el mismo contenido como respuesta.

Operación:

```text
services.Echo/parrot
```

Ejemplo:

```text
Mensaje enviado: Hola desde SDGT
Respuesta: Hola desde SDGT
```

### 9.2. Servicio Joke

Permite consultar y agregar chistes.

Operaciones:

```text
services.Joke/getJoke
services.Joke/setJoke
```

El usuario puede solicitar una cantidad de chistes o introducir un nuevo chiste en el servidor.

### 9.3. Servicio RockPaperScissors

Primer servicio adicional implementado para la Tarea 1.

Permite jugar piedra, papel o tijera contra el servidor.

Operaciones:

```text
services.RockPaperScissors/play
services.RockPaperScissors/leaderboard
```

Características:

- Registro del nombre del jugador.
- Selección de piedra, papel o tijera.
- Generación aleatoria de la jugada del servidor.
- Determinación de victoria, derrota o empate.
- Registro de victorias y derrotas.
- Clasificación de jugadores.
- Validación de entradas incorrectas.
- Manejo de errores.

### 9.4. Servicio Timer

Segundo servicio adicional implementado para la Tarea 1.

Permite administrar temporizadores mediante un nombre identificador.

Operaciones:

```text
services.Timer/start
services.Timer/check
services.Timer/close
services.Timer/list
```

Características:

- Iniciar temporizadores.
- Consultar el tiempo transcurrido.
- Cerrar temporizadores.
- Listar temporizadores activos.
- Detectar nombres duplicados.
- Validar temporizadores inexistentes.

### 9.5. Servicio TaskManager

Servicio propio desarrollado para la Tarea 2.

Su finalidad es permitir la gestión de tareas pendientes de diferentes usuarios.

Se definió mediante el archivo:

```text
src/main/proto/services/taskmanager.proto
```

Operaciones:

```text
services.TaskManager/createTask
services.TaskManager/listTasks
services.TaskManager/completeTask
```

#### Crear tarea

Entradas:

- Nombre del usuario.
- Título de la tarea.
- Identificador de solicitud generado por el cliente.

Respuesta:

- Identificador único de la tarea.
- Usuario.
- Título.
- Estado de la tarea.
- Resultado de la operación.

#### Listar tareas

Entrada:

- Nombre del usuario.

Respuesta:

- Lista de tareas correspondientes al usuario.
- Información y estado de cada tarea.
- Resultado de la operación.

#### Completar tarea

Entradas:

- Usuario.
- Identificador de la tarea.

Respuesta:

- Información de la tarea actualizada.
- Estado de finalización.
- Resultado de la operación.

#### Cumplimiento de los requisitos del servicio propio

| Requisito | Cumplimiento |
|---|---|
| Al menos dos solicitudes diferentes | Sí, dispone de tres operaciones RPC |
| Cada solicitud requiere al menos una entrada | Sí |
| Respuestas diferentes según la solicitud | Sí |
| Una respuesta contiene un campo repetido | Sí, listado de tareas |

TaskManager cumple los cuatro requisitos establecidos para el diseño del servicio propio.

También incorpora mecanismos de validación, identificadores únicos UUID e idempotencia para evitar la duplicación de tareas durante determinados reintentos.

---

## 10. Guía de uso del cliente

Al ejecutar el cliente en modo interactivo se presenta el siguiente menú:

```text
==============================================
       SISTEMA DISTRIBUIDO DE GESTION DE TAREAS
==============================================

Autor: Jhonnatan Salazar
Servidor: localhost:8000
Registry: Desactivado
Modo: Interactivo

==============================================
       MENU PRINCIPAL SDGT
==============================================

1. Servicio Echo
2. Servicio Joke
3. Piedra, papel o tijera
4. Servicio Timer
5. Gestion de tareas
0. Salir

Seleccione una opcion:
```

El usuario debe ingresar el número correspondiente al servicio que desea utilizar y presionar Enter.

### 10.1. Ejemplo de RockPaperScissors

Seleccionar la opción `3`.

```text
1. Jugar partida
2. Ver clasificacion
0. Volver
```

Seleccionar `1` e introducir el nombre del jugador.

Posteriormente, seleccionar una jugada:

```text
1. Piedra
2. Papel
3. Tijera
```

El servidor responderá con el resultado de la partida.

### 10.2. Ejemplo de Timer

Seleccionar la opción `4`.

```text
1. Iniciar temporizador
2. Consultar temporizador
3. Cerrar temporizador
4. Listar temporizadores
0. Volver
```

Para iniciar un temporizador:

```text
Seleccione una opcion: 1
Nombre: Practica
```

Para consultar el tiempo transcurrido:

```text
Seleccione una opcion: 2
Nombre: Practica
```

Para listar los temporizadores activos:

```text
Seleccione una opcion: 4
```

Para cerrar el temporizador:

```text
Seleccione una opcion: 3
Nombre: Practica
```

### 10.3. Ejemplo de TaskManager

Seleccionar la opción `5`.

```text
==============================================
              GESTION DE TAREAS
==============================================

1. Crear tarea
2. Listar tareas
3. Completar tarea
0. Volver
```

Crear una tarea:

```text
Seleccione una opcion: 1
Usuario: Jhonnatan
Titulo: Preparar informe final
```

El sistema generará un identificador UUID y mostrará la tarea con estado `PENDIENTE`.

Consultar las tareas:

```text
Seleccione una opcion: 2
Usuario: Jhonnatan
```

Completar una tarea:

```text
Seleccione una opcion: 3
Usuario: Jhonnatan
ID: identificador de la tarea
```

El usuario debe introducir el identificador obtenido durante la creación o consulta de la tarea.

Los nombres de usuario deben escribirse de manera consistente, respetando las mayúsculas y minúsculas.

### 10.4. Validación de entradas

El cliente incorpora validaciones para manejar:

- Opciones de menú incorrectas.
- Entradas numéricas inválidas.
- Nombres vacíos.
- Títulos vacíos.
- Temporizadores duplicados.
- Temporizadores inexistentes.
- Tareas inexistentes.
- Errores de comunicación gRPC.

En caso de producirse un error controlado, el cliente presenta un mensaje informativo y permite continuar utilizando el sistema.

---

## 11. Modo automático

El modo automático permite comprobar los servicios implementados sin necesidad de introducir datos manualmente.

### Terminal 1

Iniciar el servidor local:

```powershell
gradle runNode
```

### Terminal 2

Ejecutar el cliente automático:

```powershell
gradle runClient "-Pauto=1"
```

El comando también puede escribirse de la siguiente manera:

```bash
gradle runClient -Pauto=1
```

El modo automático establece una conexión directa con el servidor y no utiliza Registry.

### Distribución de pruebas

| Servicio | Número de pruebas |
|---|---:|
| Echo | 1 |
| Joke | 2 |
| RockPaperScissors | 5 |
| Timer | 8 |
| TaskManager | 10 |
| Total | 26 |

Las pruebas incluyen operaciones funcionales y casos de validación de errores.

### Resultado obtenido

```text
==============================================
       RESULTADO DE PRUEBAS AUTOMATICAS
==============================================

Total ejecutadas: 26
Pruebas aprobadas: 26
Pruebas fallidas: 0

TODAS LAS PRUEBAS FUERON EXITOSAS.

BUILD SUCCESSFUL
```

El resultado anterior fue obtenido durante las pruebas realizadas en el entorno de desarrollo.

La ejecución de estas pruebas facilita la revisión del proyecto por parte del docente.

---

## 12. Ejecución del sistema distribuido con Registry

Esta modalidad corresponde a la Tarea 3 del proyecto.

Para demostrar todas las funcionalidades distribuidas, se recomienda utilizar seis terminales independientes dentro de la carpeta raíz del proyecto.

Antes de iniciar, detener cualquier instancia anterior que utilice los mismos puertos.

### Terminal 1 - Registry

```powershell
gradle runRegistry --console=plain
```

Registry utiliza los siguientes puertos:

| Protocolo | Puerto |
|---|---:|
| Protocol Buffers | 9000 |
| JSON | 9001 |
| gRPC | 9002 |

El sistema SDGT utiliza el puerto gRPC 9002.

### Terminal 2 - Almacenamiento compartido

```powershell
Remove-Item Env:SDGT_STORAGE_TARGET -ErrorAction SilentlyContinue

$env:SDGT_STORAGE_FILE = "$env:LOCALAPPDATA\SDGT\tasks.bin"

gradle runNode "-PregOn=false" "-PservicePort=8100" "-PnodeName=AlmacenSDGT" --console=plain
```

Este componente permite almacenar y compartir las tareas entre los nodos.

No se registra en Registry, puesto que funciona como componente interno de almacenamiento.

### Terminal 3 - NodoSDGT1

```powershell
$env:SDGT_STORAGE_TARGET = "localhost:8100"

gradle runNode "-PregOn=true" "-PservicePort=8000" "-PnodeName=NodoSDGT1" --console=plain
```

### Terminal 4 - NodoSDGT2

```powershell
$env:SDGT_STORAGE_TARGET = "localhost:8100"

gradle runNode "-PregOn=true" "-PservicePort=8001" "-PnodeName=NodoSDGT2" --console=plain
```

### Terminal 5 - NodoSDGT3

```powershell
$env:SDGT_STORAGE_TARGET = "localhost:8100"

gradle runNode "-PregOn=true" "-PservicePort=8002" "-PnodeName=NodoSDGT3" --console=plain
```

Cada nodo se registrará automáticamente en Registry.

En la terminal de Registry se podrán observar mensajes similares a los siguientes:

```text
INFO: New service registered: NodoSDGT1 localhost:8000
INFO: New service registered: NodoSDGT2 localhost:8001
INFO: New service registered: NodoSDGT3 localhost:8002
```

### Terminal 6 - Cliente distribuido

```powershell
$env:SDGT_SHARED_TASKS = "true"

gradle runClient "-PregOn=true" --console=plain
```

Mantener todas las terminales abiertas mientras se realizan las pruebas.

### Resumen de ejecución

| Terminal | Componente | Puerto |
|---:|---|---:|
| 1 | Registry | 9002 |
| 2 | AlmacenSDGT | 8100 |
| 3 | NodoSDGT1 | 8000 |
| 4 | NodoSDGT2 | 8001 |
| 5 | NodoSDGT3 | 8002 |
| 6 | Cliente distribuido | Dinámico |

---

## 13. Descubrimiento dinámico de servicios

Cuando Registry se encuentra habilitado, el cliente consulta los servicios disponibles mediante las operaciones:

```text
services.Registry/getServices
services.Registry/findServers
```

El cliente obtiene:

- Nombre del servicio.
- Dirección del servidor.
- Puerto de comunicación.
- Nombre del nodo.

Los servicios se filtran para mostrar únicamente aquellos que el cliente puede utilizar.

Con tres nodos registrados y doce operaciones RPC compatibles por nodo, se obtienen 36 opciones de servicio.

Ejemplo:

```text
==============================================
           DESCUBRIMIENTO DINAMICO SDGT
==============================================

N.  SERVICIO                  DIRECCION         NODO

1   services.Echo/parrot      localhost:8000    NodoSDGT1
2   services.Echo/parrot      localhost:8001    NodoSDGT2
3   services.Echo/parrot      localhost:8002    NodoSDGT3

...

Total de servicios encontrados: 36

A. Balanceo automatico Round-Robin
R. Actualizar servicios
0. Salir

Seleccione un servicio:
```

El usuario puede seleccionar manualmente el servicio y el nodo que desea utilizar.

La opción `R` permite actualizar el listado de servicios.

---

## 14. Balanceo de carga Round-Robin

Se implementó un mecanismo de balanceo de carga del lado del cliente mediante la clase:

```text
RoundRobinBalancer.java
```

El algoritmo selecciona circularmente los nodos que proporcionan un mismo servicio.

Su funcionamiento se basa en un contador independiente para cada operación RPC.

La posición del siguiente nodo se calcula mediante:

```text
indice = contador MOD cantidad_de_nodos
```

Se utilizan las siguientes estructuras de Java:

- ConcurrentHashMap.
- AtomicInteger.
- Math.floorMod.

### Acceder al balanceo automático

En el menú de descubrimiento dinámico, seleccionar:

```text
A
```

El cliente mostrará los servicios compatibles sin repetirlos por cada nodo.

```text
==============================================
       BALANCEO DE CARGA ROUND-ROBIN
==============================================

1. services.Echo/parrot
2. services.Joke/getJoke
3. services.Joke/setJoke
4. services.RockPaperScissors/leaderboard
5. services.RockPaperScissors/play
6. services.TaskManager/completeTask
7. services.TaskManager/createTask
8. services.TaskManager/listTasks
9. services.Timer/check
10. services.Timer/close
11. services.Timer/list
12. services.Timer/start

0. Volver
```

### Prueba del balanceo

Seleccionar repetidamente el servicio Echo e introducir mensajes diferentes.

Con tres nodos disponibles y un contador recién iniciado, la distribución circular esperada es:

| Solicitud | Nodo | Puerto |
|---:|---|---:|
| 1 | NodoSDGT1 | 8000 |
| 2 | NodoSDGT2 | 8001 |
| 3 | NodoSDGT3 | 8002 |
| 4 | NodoSDGT1 | 8000 |
| 5 | NodoSDGT2 | 8001 |
| 6 | NodoSDGT3 | 8002 |

El orden puede variar si se producen cambios en los nodos disponibles o si el contador ya ha sido utilizado.

Durante las pruebas realizadas se comprobó que las solicitudes se asignaban automáticamente a diferentes nodos.

---

## 15. Almacenamiento compartido

Para mantener la consistencia de las tareas, se incorporó un componente centralizado de almacenamiento accesible mediante gRPC.

Los tres nodos de servicio pueden utilizar el mismo almacenamiento configurando la variable:

```powershell
$env:SDGT_STORAGE_TARGET = "localhost:8100"
```

El componente AlmacenSDGT conserva la información de las tareas mediante un archivo persistente.

En la configuración propuesta, dicho archivo se encuentra en:

```text
%LOCALAPPDATA%\SDGT\tasks.bin
```

### Características

- Acceso compartido a las tareas.
- Identificación mediante UUID.
- Persistencia de los datos.
- Filtrado de tareas por usuario.
- Actualización del estado de las tareas.
- Prevención de duplicación mediante identificadores de solicitud.

### Prueba de consistencia

1. Iniciar Registry, almacenamiento y los tres nodos.
2. Ejecutar el cliente distribuido.
3. Crear una tarea desde NodoSDGT1.
4. Consultar las tareas desde NodoSDGT3.
5. Comprobar que se conserva el mismo identificador, usuario, título y estado.

Durante las pruebas del proyecto se recuperó correctamente desde NodoSDGT3 una tarea creada inicialmente mediante NodoSDGT1.

Esto permitió comprobar la consistencia de los datos entre ambos nodos mediante el almacenamiento compartido.

El almacenamiento compartido se aplica a TaskManager. Los estados de otros servicios, como Timer y RockPaperScissors, pueden permanecer asociados al nodo que los ejecuta.

---

## 16. Tolerancia a fallos

El cliente distribuido incorpora mecanismos para detectar errores de comunicación y realizar reintentos seguros en nodos alternativos.

La implementación se encuentra en:

```text
DistributedClient.java
```

### Mecanismos implementados

| Mecanismo | Descripción |
|---|---|
| Timeout | Límite de tres segundos por intento RPC |
| Detección de fallos | Manejo de UNAVAILABLE y DEADLINE_EXCEEDED |
| Failover | Selección de otro nodo compatible |
| Reintentos seguros | Aplicados a operaciones autorizadas |
| Exclusión temporal | Evita seleccionar inmediatamente un nodo que ha fallado |
| Recuperación | Permite volver a considerar el nodo posteriormente |
| Idempotencia | Conservación del identificador de solicitud al reintentar la creación de una tarea |
| Manejo de excepciones | Permite continuar utilizando el cliente |

Los reintentos automáticos se aplican a Echo y a las operaciones compatibles de TaskManager cuando se utiliza almacenamiento compartido.

No se repiten indiscriminadamente operaciones que podrían generar efectos duplicados o depender del estado particular de un nodo.

### Procedimiento para comprobar la tolerancia a fallos

1. Iniciar el sistema distribuido siguiendo el apartado 12.
2. Comprobar que los tres nodos se encuentren registrados.
3. Crear y consultar una tarea utilizando TaskManager.
4. Detener únicamente NodoSDGT2 mediante `Ctrl + C`.
5. Mantener activos Registry, AlmacenSDGT, NodoSDGT1 y NodoSDGT3.
6. Desde el cliente, seleccionar una operación segura como TaskManager/listTasks.
7. Si se selecciona el nodo detenido, comprobar el mensaje de error y el reintento hacia otro nodo.
8. Verificar que la solicitud recibe una respuesta exitosa desde un nodo alternativo.
9. Reiniciar NodoSDGT2 utilizando el comando correspondiente.
10. Comprobar su nuevo registro y disponibilidad.

### Ejemplo esperado de recuperación

```text
[RPC] Destino: NodoSDGT2 localhost:8001

[FALLO] NodoSDGT2 localhost:8001 | UNAVAILABLE

[FAILOVER] Reintentando la misma solicitud en NodoSDGT3

[RPC] Destino: NodoSDGT3 localhost:8002

[FAILOVER] Respuesta recibida desde: NodoSDGT3 localhost:8002
```

### Resultados observados

Durante las pruebas se comprobó:

- Detección de nodos no disponibles.
- Ejecución de reintentos automáticos.
- Selección de diferentes nodos alternativos.
- Manejo de excepciones gRPC.
- Continuidad del menú del cliente ante errores.
- Nuevo registro de un nodo después de reiniciarlo.

También se comprobó que, cuando ningún nodo puede completar una solicitud, el cliente informa del error y permite continuar utilizando la aplicación.

La recuperación exitosa de una solicitud durante la caída controlada de un único nodo constituye una comprobación final pendiente de documentar.

---

## 17. Parámetros de configuración

El archivo `build.gradle` permite configurar los componentes sin modificar el código Java.

| Parámetro | Valor predeterminado | Descripción |
|---|---|---|
| registryHost | localhost | Dirección de Registry |
| protobufPort | 9000 | Puerto Protobuf del Registry |
| jsonPort | 9001 | Puerto JSON del Registry |
| grpcPort | 9002 | Puerto gRPC del Registry |
| serviceHost | localhost | Dirección del servidor |
| servicePort | 8000 | Puerto del nodo |
| nodeName | NodoSDGT | Nombre del nodo |
| message | Hola desde SDGT | Mensaje predeterminado |
| regOn | false | Habilitar o deshabilitar Registry |
| auto | 0 | Habilitar el modo automático |

### Variables de entorno

| Variable | Función |
|---|---|
| SDGT_STORAGE_TARGET | Dirección gRPC del almacenamiento compartido |
| SDGT_STORAGE_FILE | Ruta del archivo persistente |
| SDGT_SHARED_TASKS | Habilita el comportamiento de tareas compartidas en el cliente |

### Ejemplo de nodo personalizado

```powershell
gradle runNode "-PregOn=true" "-PserviceHost=localhost" "-PservicePort=8005" "-PnodeName=NodoPersonalizado"
```

### Ejemplo de conexión directa

```powershell
gradle runClient "-PserviceHost=localhost" "-PservicePort=8005"
```

---

## 18. Resultados obtenidos

Durante el desarrollo se obtuvieron los siguientes resultados:

| Indicador | Resultado |
|---|---|
| Compilación del proyecto | Exitosa |
| Servicios originales conservados | 2 |
| Servicios adicionales implementados | 2 |
| Servicios propios implementados | 1 |
| Servicios funcionales totales | 5 |
| Operaciones RPC funcionales | 12 |
| Nodos registrados simultáneamente | 3 |
| Opciones de servicio descubiertas | 36 |
| Pruebas automáticas ejecutadas | 26 |
| Pruebas automáticas aprobadas | 26 |
| Pruebas automáticas fallidas | 0 |
| Porcentaje de aprobación | 100 % |
| Descubrimiento dinámico | Comprobado |
| Balanceo Round-Robin | Comprobado |
| Consistencia entre nodos 1 y 3 | Comprobada |
| Detección de fallos | Comprobada |
| Reintentos automáticos | Comprobados |
| Recuperación exitosa durante la caída de un nodo | Pendiente de evidencia final |

Los resultados obtenidos permiten demostrar el funcionamiento de los servicios gRPC, el registro de múltiples nodos, el descubrimiento dinámico y los mecanismos implementados para la distribución y recuperación de solicitudes.

---

## 19. Cumplimiento de los requisitos

### Tarea 1 - Inicio de servicios localmente

- [x] Ejecución del servidor mediante `gradle runNode`.
- [x] Ejecución del cliente mediante `gradle runClient`.
- [x] Implementación de RockPaperScissors.
- [x] Implementación de Timer.
- [x] Conservación de los archivos `.proto` originales.
- [x] Menú interactivo.
- [x] Modo automático mediante `gradle runClient -Pauto=1`.
- [x] Validación de entradas y manejo de errores.

### Tarea 2 - Servicio propio

- [x] Creación del archivo `taskmanager.proto`.
- [x] Definición de tres solicitudes RPC.
- [x] Solicitudes con parámetros de entrada.
- [x] Respuestas diferentes según la operación.
- [x] Respuesta con campo repetido.
- [x] Implementación en el servidor.
- [x] Implementación en el cliente.
- [x] Integración con el modo automático.

### Tarea 3 - Construcción de una red de nodos

- [x] Ejecución mediante `gradle runRegistry`.
- [x] Registro automático de nodos.
- [x] Ejecución de múltiples servidores.
- [x] Descubrimiento dinámico.
- [x] Filtrado de servicios compatibles.
- [x] Visualización de host, puerto y nombre del nodo.
- [x] Selección manual del nodo.
- [x] Ejecución de solicitudes gRPC.
- [x] Balanceo automático Round-Robin.
- [x] Detección de fallos.
- [x] Reintentos automáticos.
- [x] Consistencia de tareas entre nodos.
- [ ] Evidencia final de recuperación exitosa ante la caída de un nodo.

### Documentación y entrega

- [x] Descripción general del proyecto.
- [x] Requisitos e instrucciones de instalación.
- [x] Comandos de ejecución.
- [x] Guía de uso.
- [x] Descripción de los servicios.
- [x] Documentación de resultados y limitaciones.
- [x] Informe académico con evidencias fotográficas.
- [ ] Incorporación del enlace del screencast.
- [ ] Verificación mediante clonación limpia del repositorio.
- [ ] Comprobación final del archivo comprimido de entrega.

### Criterios de evaluación

| Criterio | Puntuación máxima | Funcionalidad desarrollada |
|---|---:|---|
| C1 | 7 puntos | Implementación gRPC, servicios y robustez |
| C2 | 10 puntos | Registro y descubrimiento dinámico |
| C3 | 9 puntos | Balanceo de carga Round-Robin |
| C4 | 5 puntos | Tolerancia a fallos |
| C5 | 3 puntos | Documentación y screencast |
| Total | 34 puntos | Objetivo de evaluación |

---

## 20. Limitaciones y mejoras futuras

### Funcionalidades logradas

El proyecto cuenta con una implementación funcional de los servicios gRPC, un cliente interactivo, pruebas automáticas, registro dinámico de nodos, balanceo de carga y mecanismos de tolerancia a fallos.

Asimismo, se incorporó almacenamiento compartido para mantener la consistencia de las tareas entre diferentes servidores.

### Limitaciones

- Registry constituye un punto único de fallo.
- El almacenamiento centralizado también constituye un punto único de fallo.
- No se implementó replicación independiente del almacenamiento.
- Las pruebas del sistema SDGT se realizaron localmente utilizando múltiples procesos.
- No se implementó comunicación cifrada mediante TLS.
- No se incorporaron mecanismos avanzados de autenticación y autorización.
- Los servicios con estado local, como Timer y RockPaperScissors, no comparten necesariamente sus datos entre nodos.
- La solución está orientada a un entorno académico.
- La recuperación exitosa mediante failover requiere completar su comprobación final.

La disponibilidad de los TaskServers no implica alta disponibilidad absoluta de todos los componentes del sistema.

### Mejoras futuras

- Implementación de almacenamiento replicado.
- Replicación del servidor Registry.
- Incorporación de una base de datos distribuida.
- Comunicación cifrada mediante TLS.
- Autenticación y autorización de usuarios.
- Implementación de mecanismos periódicos de comprobación de disponibilidad.
- Monitorización y métricas de rendimiento.
- Despliegue en múltiples máquinas físicas o virtuales.
- Desarrollo de una interfaz gráfica.
- Automatización del despliegue mediante contenedores.

---

## 21. Solución de problemas

### Error de puerto ocupado

Si un componente no puede iniciarse porque el puerto está ocupado, ejecutar:

```powershell
netstat -ano | findstr ":8000"
```

También se pueden comprobar los demás puertos:

```powershell
netstat -ano | findstr ":8001"
netstat -ano | findstr ":8002"
netstat -ano | findstr ":8100"
netstat -ano | findstr ":9002"
```

Detener la instancia anterior desde su terminal mediante `Ctrl + C`.

### Error UNAVAILABLE

Comprobar que el nodo de servicio, Registry y almacenamiento correspondiente se encuentren activos.

Para verificar la conectividad TCP:

```powershell
$ports = 8000,8001,8002,8100,9002

foreach ($port in $ports) {
    $active = Test-NetConnection localhost -Port $port -InformationLevel Quiet -WarningAction SilentlyContinue
    Write-Host "Puerto $port : $active"
}
```

Un resultado `True` indica que el puerto acepta conexiones TCP.

Esto no garantiza por sí solo que todas las operaciones gRPC estén funcionando correctamente.

### Problemas de compilación

Ejecutar:

```powershell
gradle --stop
gradle clean build --rerun-tasks --console=plain
```

Este procedimiento debe realizarse después de detener los componentes que estén utilizando Gradle.

### Clases gRPC no reconocidas en Visual Studio Code

Regenerar las clases:

```powershell
gradle generateProto
```

Si el editor continúa mostrando errores, ejecutar desde la paleta de comandos:

```text
Java: Clean Java Language Server Workspace
```

### Advertencias relacionadas con sun.misc.Unsafe

Durante la ejecución con Java 24 pueden aparecer advertencias relacionadas con métodos utilizados por la versión de gRPC y Netty del código base.

Estas advertencias no impidieron la compilación ni la ejecución de las pruebas realizadas.

Se recomienda utilizar Java 21 para el entorno de evaluación, siempre que sea compatible con la configuración disponible.

### Registry no disponible

Comprobar que se haya ejecutado primero:

```powershell
gradle runRegistry
```

Posteriormente, iniciar los nodos con:

```powershell
gradle runNode "-PregOn=true"
```

### No se encuentran tareas

Comprobar:

- Que el nombre del usuario coincida exactamente.
- Que exista al menos una tarea registrada.
- Que el almacenamiento compartido se encuentre activo.
- Que los nodos utilicen el mismo `SDGT_STORAGE_TARGET`.

### Finalización del sistema

Para cerrar correctamente el entorno de pruebas:

1. Salir del cliente mediante la opción `0`.
2. Detener los tres nodos.
3. Detener el almacenamiento compartido.
4. Detener Registry.

Los procesos de servidor pueden detenerse mediante `Ctrl + C`.

---

## 22. Screencast

El video demostrativo presenta el funcionamiento del Sistema Distribuido de Gestión de Tareas.

### Enlace del video

**Pendiente de incorporar el enlace definitivo del screencast.**

### Contenido de la demostración

- Presentación del proyecto.
- Explicación breve de la arquitectura.
- Estructura del código fuente.
- Compilación mediante Gradle.
- Ejecución local sin Registry.
- Funcionamiento de RockPaperScissors.
- Funcionamiento de Timer.
- Creación, listado y finalización de tareas.
- Ejecución de las 26 pruebas automáticas.
- Inicio del Registry.
- Registro de los tres nodos.
- Descubrimiento dinámico de servicios.
- Selección manual de nodos.
- Balanceo Round-Robin.
- Consistencia de datos mediante almacenamiento compartido.
- Detección de fallos y recuperación de solicitudes.
- Reincorporación de nodos.
- Resultados y conclusiones.

---

## 23. Repositorio GitHub

Repositorio del proyecto:

https://github.com/Jhonna555/Salazar_Jhonnatan_ProyectoSDGT

### Clonación

```powershell
git clone https://github.com/Jhonna555/Salazar_Jhonnatan_ProyectoSDGT.git
```

### Validación desde una clonación limpia

Antes de realizar la entrega definitiva, se debe clonar el repositorio en una carpeta diferente a la utilizada durante el desarrollo.

```powershell
git clone https://github.com/Jhonna555/Salazar_Jhonnatan_ProyectoSDGT.git SDGT_Verificacion
```

```powershell
cd SDGT_Verificacion
```

```powershell
gradle clean build --console=plain
```

Posteriormente, comprobar la ejecución del servidor y del cliente mediante los comandos establecidos en este documento.

### Formato de entrega

El archivo comprimido final deberá denominarse:

```text
Salazar_Jhonnatan_ProyectoSDGT.zip
```

Debe incluir:

- Código fuente completo.
- Archivos Protocol Buffers.
- Librería Registry.jar.
- Archivo build.gradle.
- Archivo settings.gradle.
- Archivo README.md.
- Otros archivos necesarios para la ejecución.
- Enlace del screencast.

No es necesario incluir las carpetas de caché o compilación generadas automáticamente, como `.gradle` y `build`.

---

## 24. Conclusiones

Mediante el desarrollo de este proyecto, logré aplicar los conocimientos adquiridos durante la asignatura de Principios de Sistemas de Software Distribuido, implementando un sistema funcional basado en gRPC y Protocol Buffers. Esto me permitió comprender cómo diferentes componentes pueden comunicarse mediante solicitudes remotas dentro de una arquitectura distribuida.

La implementación de Registry y del algoritmo Round-Robin me permitió comprender la importancia del descubrimiento dinámico de servicios y la distribución de solicitudes entre múltiples nodos. Asimismo, pude reconocer la importancia de la tolerancia a fallos y la consistencia de datos mediante mecanismos de detección de errores, reintentos y almacenamiento compartido.

Durante el desarrollo del proyecto, fortalecí mis habilidades de programación en Java, configuración de Gradle, resolución de problemas y ejecución de pruebas funcionales. La aprobación de las 26 pruebas automáticas permitió comprobar el funcionamiento de los servicios implementados y consolidar los conocimientos adquiridos durante la asignatura.

---

## 25. Autor

**Salazar Cadena Jhonnatan Francisco**

Estudiante de Ingeniería en Software.

Universidad Internacional del Ecuador (UIDE).

Asignatura: Principios de Sistemas de Software Distribuido.

Proyecto Final - 2026.

---

**Sistema Distribuido de Gestión de Tareas (SDGT) - Versión 1.0.0**
