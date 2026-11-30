# Acceso a Datos · RA1 · Ignacio Ruiz Treiyer

**Temática:** club de senderismo de Sierra Nevada.  
**Entorno:** JDK 25 · IntelliJ IDEA 2026.2 · JUnit 6.1.3 · Maven.  
**Repositorio:** Enlace público de GitHub/GitLab]](https://github.com/Ignacio-DAM/Acceso-a-Datos-Ficheros-

Todos los datos que utilizo son inventados, no hay datos personales reales.

## Cómo ejecutar el proyecto

1. Abro el proyecto desde IntelliJ usando el archivo `pom.xml`.
2. Dejo que Maven descargue las dependencias.
3. Ejecuto `ad.ra1.app.Main` y elijo una opción del menú.
4. Para ejecutar las pruebas, hago clic derecho en `src/test/java` y selecciono **Run All Tests**.
5. Los archivos que genera el programa se guardan en `salida/`.

La aplicación utiliza Java sin dependencias externas. JUnit solo lo uso para las pruebas.

## Estructura del proyecto

- `datos/`: archivos XML, CSV y XML preparados para probar errores.
- `xslt/`: hojas de transformación XML.
- `src/main/java/`: código principal del proyecto.
- `src/test/java/`: pruebas JUnit.
- `docs/javadoc/`: documentación generada.
- `evidencias/`: capturas de cada apartado.

## a) Gestión de ficheros y directorios

He creado la clase `GestorFicheros`, que utiliza `Path` y `Files` para trabajar con archivos y carpetas.

Permite crear, copiar, mover, listar, buscar, consultar tamaños y atributos, y eliminar archivos y directorios. También he añadido una comprobación para evitar rutas peligrosas, como `../../secreto.txt`.

En la opción 1 del menú hago una demostración de estas operaciones.

**Evidencias:** `AD-1.a_antes.png`, `AD-1.a_despues.png` y `AD-1.a_consola.png`.

## b) Formas de acceso a ficheros

He trabajado con CSV, binario secuencial y acceso aleatorio mediante `RandomAccessFile`.

También he comparado distintas formas de lectura:

| Método | Ventajas | Inconvenientes |
|---|---|---|
| CSV | Fácil de leer y modificar | Ocupa más espacio |
| Binario secuencial | Rápido y compacto | No es legible directamente |
| Binario aleatorio | Permite ir directamente a un registro | Necesita registros de tamaño fijo |
| XML DOM | Fácil de consultar y modificar | Consume más memoria |
| XML SAX/StAX | Consume poca memoria | La lectura es más limitada |

Para mi proyecto he elegido XML con DOM porque tengo pocas excursiones y necesito consultar y modificar sus datos. Además, puedo convertir el XML a otros formatos. Mantengo CSV para importar y exportar información y el acceso aleatorio como ejemplo de consulta directa.

### Mediciones

He preparado un benchmark con 200.000 líneas y cinco ejecuciones por método. Estos son los resultados obtenidos en mi equipo:

| Método | Tiempo |
|---|---|
| `BufferedReader` | [PENDIENTE] ms |
| `Files.readAllLines` | [PENDIENTE] ms |
| `Files.lines` | [PENDIENTE] ms |
| `Scanner.nextLine` | [PENDIENTE] ms |

Las mediciones no son definitivas porque dependen del equipo, del disco y de la caché del sistema. Además, la JVM puede tardar un poco en calentarse. Con archivos más grandes también importa mucho la memoria que utiliza cada método.

**Evidencias:** `AD-1.b_benchmark.png` y `AD-1.b_aleatorio.png`.

## c) Lectura de XML

He creado un XML con seis excursiones y he utilizado tres formas de lectura: DOM, SAX y StAX. Las tres devuelven la misma lista de excursiones.

También he añadido dos consultas XPath: una para buscar por identificador y otra para buscar excursiones según su distancia.

Para evitar problemas de seguridad, he configurado los analizadores para prohibir DOCTYPE y evitar ataques XXE.

Para leer un XML de 2 GB utilizaría StAX. DOM carga todo el árbol en memoria, por lo que necesitaría demasiada memoria. StAX permite leer el archivo poco a poco y controlar la lectura desde el propio programa.

**Evidencia:** `AD-1.c_lectura.png`.

## d) Escritura de XML

He creado la clase `EscritorXml`, que permite crear XML utilizando DOM y StAX.

También puedo añadir excursiones, modificar las plazas disponibles y eliminar excursiones existentes.

He tenido en cuenta los errores de identificadores repetidos o inexistentes. Para evitar problemas con caracteres especiales, no construyo el XML concatenando cadenas, sino que dejo que el propio sistema escape caracteres como `&` y `<`.

Además, antes de sustituir un XML guardo los cambios en un archivo temporal y después reemplazo el original.

**Evidencias:** `AD-1.d_xml.png` y `AD-1.d_modificar.png`.

## e) Conversión de XML

He creado la clase `ConversorXml` para convertir los datos a otros formatos:

- **HTML:** utilizo XSLT para mostrar las excursiones en una tabla ordenada por distancia. También cambio el color según las plazas disponibles.
- **CSV:** utilizo XSLT para generar un archivo que pueda abrirse en una hoja de cálculo.
- **JSON:** lo genero desde Java leyendo el XML con StAX y escapando los caracteres especiales.

Utilizaría HTML para consultar la información desde un navegador, CSV para trabajar con los datos en una hoja de cálculo y JSON para intercambiar información con páginas web o servicios. Mantendría XML como formato principal para guardar los datos de las excursiones.

**Evidencias:** `AD-1.e_html.png` y `AD-1.e_csv_json.png`.

## f) Gestión de excepciones

He creado mi propia excepción, `ExcursionesException`, para controlar los errores relacionados con las excursiones.

La gestión de errores está centralizada en `ServicioExcursiones`. He preparado casos para comprobar qué ocurre cuando falta un archivo, el XML está mal formado, hay datos incorrectos o se intenta acceder a un archivo sin permisos.

Los mensajes que ve el usuario son sencillos y no muestran rutas completas. Los detalles técnicos se guardan mediante `Logger`.

He ordenado los `catch` de los errores más concretos a los más generales. Esto es importante porque algunas excepciones heredan de otras. Si capturase primero una excepción general, podría impedir que se ejecutasen las capturas más específicas. Por eso dejo `catch (Exception)` para el final.

**Evidencia:** `AD-1.f_errores.png`.

## g) Pruebas y documentación

He preparado 67 pruebas JUnit repartidas en seis clases. De ellas, 31 comprueban diferentes situaciones de error.

He utilizado `@TempDir` en las pruebas que necesitan crear archivos, para no modificar los datos originales del proyecto.

También he generado la documentación Javadoc de los métodos públicos.

**Cobertura medida con IntelliJ:** [PENDIENTE: porcentaje de cobertura].

Para generar de nuevo el Javadoc utilizo **Tools > Generate JavaDoc** y guardo el resultado en `docs/javadoc/`.

### Plan de pruebas

| ID | Prueba | Resultado |
|---|---|---|
| P-01 | Copiar un archivo cuando el destino ya existe | OK |
| P-02 | Eliminar un directorio con contenido | OK |
| P-03 | Intentar acceder a una ruta peligrosa | OK |
| P-04 | Leer XML con DOM, SAX y StAX | OK |
| P-05 | Rechazar un XML con DOCTYPE | OK |
| P-06 | Leer una distancia con formato incorrecto | OK |
| P-07 | Modificar un registro mediante acceso aleatorio | OK |
| P-08 | Leer un archivo binario dañado | OK |
| P-09 | Guardar y leer caracteres especiales en XML | OK |
| P-10 | Añadir una excursión con ID repetido | OK |
| P-11 | Generar JSON con comillas en el nombre | OK |
| P-12 | Comprobar que los errores no muestran rutas completas | OK |
| P-13 | Crear una copia de seguridad que ya existe | OK |
| P-14 | Introducir una dificultad no válida | OK |

**Evidencias:** `AD-1.g_pruebas.png`, `AD-1.g_cobertura.png` y `AD-1.g_javadoc.png`.

---

## Conclusión

Con este proyecto he trabajado los diferentes apartados de la RA1: gestión de ficheros, formas de acceso, lectura y escritura XML, conversiones, excepciones y pruebas.

He intentado que todo esté relacionado con el club de senderismo para que los ejemplos tengan sentido y no sean simplemente ejercicios separados.
