# 🗄️ Acceso a Datos (AD)

> **Guía completa y consolidada del módulo**: desde los fundamentos de Spring Boot, la arquitectura en capas (`Controller` → `Service` → `Repository`), DTOs y operaciones REST, pasando por procedimientos almacenados y el mapeo avanzado con Hibernate/JPA (`Specifications`, paginación, JPQL y transacciones), hasta bases de datos objeto-relacionales con **JSONB en PostgreSQL** y bases de datos orientadas a objetos.

## 📋 Índice Completo del Temario

1. [Tema 1 — Manejo de Conectores y Herramientas ORM](#tema-1--manejo-de-conectores-y-herramientas-orm)
   * [1.1 Fundamentos de Spring Boot y Arquitectura en Capas](#11-fundamentos-de-spring-boot-y-arquitectura-en-capas)
   * [1.2 Conectores y protocolos](#12-conectores-y-protocolos)
   * [1.3 DTOs y Operaciones REST (`Controller` → `Service` → `Repository`)](#13-dtos-y-operaciones-rest-controller--service--repository)
   * [1.4 CRUD y transacciones con Spring Data JPA](#14-crud-y-transacciones-con-spring-data-jpa)
   * [1.5 Procedimientos almacenados](#15-procedimientos-almacenados)
   * [1.6 Hibernate a fondo — Decisiones de mapeo, dueño de relación y ciclo de vida](#16-hibernate-a-fondo--decisiones-de-mapeo-dueño-de-relación-y-ciclo-de-vida)
   * [1.7 Consultas dinámicas — Specifications y paginación](#17-consultas-dinámicas--specifications-y-paginación)
   * [1.8 Consultas JPQL, proyecciones DTO y propagación de transacciones](#18-consultas-jpql-proyecciones-dto-y-propagación-de-transacciones)
2. [Tema 2 — Bases de Datos Objeto-Relacionales](#tema-2--bases-de-datos-objeto-relacionales)
   * [2.1 Persistencia de objetos con JSONB](#21-persistencia-de-objetos-con-jsonb)
   * [2.2 Consultas sobre JSONB (`@>`, `?`, `->`, `->>`)](#22-consultas-sobre-jsonb----)
   * [2.3 Bases de datos orientadas a objetos (BDOO)](#23-bases-de-datos-orientadas-a-objetos-bdoo)
3. [Chuleta Rápida de Anotaciones y Patrones](#chuleta-rápida-de-anotaciones-y-patrones)

---

## Tema 1 — Manejo de Conectores y Herramientas ORM

### 1.1 Fundamentos de Spring Boot y Arquitectura en Capas

Spring Boot simplifica el acceso a datos mediante **inyección de dependencias (IoC)**, autoconfiguración del `DataSource` y gestión automática del pool de conexiones (**HikariCP** por defecto).

#### Flujo de responsabilidades por capas

```text
[ Cliente HTTP (JSON) ]
         │
         ▼
┌─────────────────────┐
│     Controller      │  Recibe/devuelve DTOs, valida (@Valid) y define códigos HTTP.
└────────┬────────────┘
         │ DTOs
         ▼
┌─────────────────────┐
│       Service       │  Lógica de negocio, reglas, mapeo DTO ↔ Entity y @Transactional.
└────────┬────────────┘
         │ Entidades / Proyecciones
         ▼
┌─────────────────────┐
│     Repository      │  Acceso a BD mediante Spring Data JPA, JPQL o Specifications.
└────────┬────────────┘
         │ SQL generado por Hibernate
         ▼
[ Base de Datos (PostgreSQL) ]
```

#### Configuración base en `application.yml`

```yaml
spring:
  datasource:
    url: jdbc:postgresql://localhost:5432/tienda_db
    username: ${DB_USER:postgres}
    password: ${DB_PASS:postgres}
    hikari:
      maximum-pool-size: 10
      connection-timeout: 30000
  jpa:
    hibernate:
      ddl-auto: validate # En producción: validate o none (nunca create/update)
    show-sql: true
    properties:
      hibernate:
        format_sql: true
```

### 1.2 Conectores y protocolos

Un **conector (driver)** traduce las operaciones de acceso a datos al protocolo binario nativo de cada motor de base de datos (por ejemplo, el protocolo frontend/backend de PostgreSQL sobre TCP/IP).

| Concepto | Descripción | Uso en Spring Boot |
| :--- | :--- | :--- |
| **Driver Tipo 4 (Nativo)** | 100 % Java puro. Se comunica directamente por sockets TCP con el SGBD sin librerías nativas del SO. | Dependencia en `pom.xml` (`org.postgresql:postgresql`). |
| **Pool de conexiones (HikariCP)** | Mantiene un conjunto de conexiones TCP abiertas y reutilizables para evitar el coste de abrir/cerrar sockets en cada petición. | Configurado automáticamente por `spring-boot-starter-data-jpa`. |
| **Dialecto de Hibernate** | Adapta el SQL generado por el ORM a las particularidades sintácticas del SGBD destino. | `PostgreSQLDialect` (detectado automáticamente). |

### 1.3 DTOs y Operaciones REST (`Controller` → `Service` → `Repository`)

#### ¿Por qué usar DTOs (*Data Transfer Objects*) y nunca exponer `@Entity` en la API?
1. **Seguridad:** Evita exponer campos sensibles (hashes de contraseña, claves internas) o permitir *Mass Assignment* (que el cliente modifique campos como `id` o `rol`).
2. **Rendimiento y Lazy Loading:** Evita serializar grafos infinitos de relaciones bidireccionales o disparar excepciones `LazyInitializationException` al convertir a JSON.
3. **Desacoplamiento:** Permite cambiar el esquema de la base de datos sin romper el contrato JSON de los clientes.

#### 1. Definición de DTOs con `record` de Java

```java
// DTO de entrada para creación (POST)
public record ProductoCreateRequest(
    @NotBlank(message = "El nombre es obligatorio")
    String nombre,

    @NotNull(message = "El precio es obligatorio")
    @Positive(message = "El precio debe ser mayor que 0")
    BigDecimal precio,

    @NotNull(message = "La categoría es obligatoria")
    Long categoriaId
) {}

// DTO de entrada para actualización completa (PUT) o parcial (PATCH)
public record ProductoUpdateRequest(
    @NotBlank String nombre,
    @Positive BigDecimal precio
) {}

// DTO de salida hacia el cliente (JSON limpio y plano)
public record ProductoResponse(
    Long id,
    String nombre,
    BigDecimal precio,
    String categoriaNombre
) {}
```

#### 2. Capa `Repository` (Acceso a datos)

```java
public interface ProductoRepository extends JpaRepository<Producto, Long> {
    List<Producto> findByCategoriaId(Long categoriaId);
    boolean existsByNombreIgnoreCase(String nombre);
}
```

#### 3. Capa `Service` (Lógica de negocio, transacciones y mapeo Entity ↔ DTO)

```java
@Service
public class ProductoService {

    private final ProductoRepository productoRepository;
    private final CategoriaRepository categoriaRepository;

    public ProductoService(ProductoRepository productoRepository,
                           CategoriaRepository categoriaRepository) {
        this.productoRepository = productoRepository;
        this.categoriaRepository = categoriaRepository;
    }

    @Transactional(readOnly = true)
    public List<ProductoResponse> listarTodos() {
        return productoRepository.findAll()
            .stream()
            .map(this::toResponse)
            .toList();
    }

    @Transactional(readOnly = true)
    public ProductoResponse buscarPorId(Long id) {
        Producto producto = productoRepository.findById(id)
            .orElseThrow(() -> new RecursoNoEncontradoException("Producto no encontrado: " + id));
        // Dentro de @Transactional(readOnly = true), acceder a producto.getCategoria().getNombre()
        // carga la relación LAZY sin lanzar LazyInitializationException
        return toResponse(producto);
    }

    @Transactional
    public ProductoResponse crear(ProductoCreateRequest dto) {
        if (productoRepository.existsByNombreIgnoreCase(dto.nombre())) {
            throw new ConflictoNegocioException("Ya existe un producto con ese nombre");
        }
        Categoria categoria = categoriaRepository.findById(dto.categoriaId())
            .orElseThrow(() -> new RecursoNoEncontradoException("Categoría no encontrada: " + dto.categoriaId()));

        Producto entidad = new Producto();
        entidad.setNombre(dto.nombre());
        entidad.setPrecio(dto.precio());
        entidad.setCategoria(categoria);

        Producto guardado = productoRepository.save(entidad);
        return toResponse(guardado);
    }

    @Transactional
    public ProductoResponse actualizar(Long id, ProductoUpdateRequest dto) {
        Producto existente = productoRepository.findById(id)
            .orElseThrow(() -> new RecursoNoEncontradoException("Producto no encontrado: " + id));

        // Dirty Checking: al estar gestionada, Hibernate ejecutará el UPDATE al hacer commit
        // sin necesidad de llamar explícitamente a productoRepository.save(existente)
        existente.setNombre(dto.nombre());
        existente.setPrecio(dto.precio());

        return toResponse(existente);
    }

    @Transactional
    public void eliminar(Long id) {
        if (!productoRepository.existsById(id)) {
            throw new RecursoNoEncontradoException("Producto no encontrado: " + id);
        }
        productoRepository.deleteById(id);
    }

    // Mapper privado Entity -> DTO
    private ProductoResponse toResponse(Producto p) {
        return new ProductoResponse(
            p.getId(),
            p.getNombre(),
            p.getPrecio(),
            p.getCategoria().getNombre()
        );
    }
}
```

#### 4. Capa `Controller` (Operaciones REST y códigos de estado HTTP)

| Operación REST | Método Java | Ruta | Código HTTP de éxito |
| :--- | :--- | :--- | :--- |
| Listar colección | `@GetMapping` | `GET /api/productos` | `200 OK` |
| Obtener detalle | `@GetMapping("/{id}")` | `GET /api/productos/1` | `200 OK` (o `404 Not Found`) |
| Crear recurso | `@PostMapping` | `POST /api/productos` | `201 Created` + cabecera `Location` |
| Actualizar recurso | `@PutMapping("/{id}")` | `PUT /api/productos/1` | `200 OK` |
| Eliminar recurso | `@DeleteMapping("/{id}")` | `DELETE /api/productos/1` | `204 No Content` |

```java
@RestController
@RequestMapping("/api/productos")
public class ProductoController {

    private final ProductoService productoService;

    public ProductoController(ProductoService productoService) {
        this.productoService = productoService;
    }

    @GetMapping
    public ResponseEntity<List<ProductoResponse>> listar() {
        return ResponseEntity.ok(productoService.listarTodos());
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProductoResponse> obtenerPorId(@PathVariable Long id) {
        return ResponseEntity.ok(productoService.buscarPorId(id));
    }

    @PostMapping
    public ResponseEntity<ProductoResponse> crear(@Valid @RequestBody ProductoCreateRequest request) {
        ProductoResponse creado = productoService.crear(request);
        URI location = URI.create("/api/productos/" + creado.id());
        return ResponseEntity.created(location).body(creado);
    }

    @PutMapping("/{id}")
    public ResponseEntity<ProductoResponse> actualizar(@PathVariable Long id,
                                                       @Valid @RequestBody ProductoUpdateRequest request) {
        return ResponseEntity.ok(productoService.actualizar(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        productoService.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
```

### 1.4 CRUD y transacciones con Spring Data JPA

Spring Data JPA genera automáticamente las consultas SQL a partir del nombre de los métodos (*Query Methods*) o de los métodos heredados de `JpaRepository`.

```java
@Entity
@Table(name = "categorias")
public class Categoria {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 80)
    private String nombre;

    // Constructor vacío obligatorio para JPA + getters y setters
}

public interface CategoriaRepository extends JpaRepository<Categoria, Long> {
    Optional<Categoria> findByNombreIgnoreCase(String nombre);
    List<Categoria> findByNombreContainingIgnoreCaseOrderByNombreAsc(String fragmento);
    long countByNombreStartingWith(String prefijo);
}
```

* **`@Transactional`:** Garantiza atomicidad (*todo o nada*). Si se lanza una `RuntimeException` dentro del método del `Service`, Spring revierte automáticamente todas las operaciones en BD (`rollback`).
* **`@Transactional(readOnly = true)`:** Desactiva el *dirty checking* de Hibernate en consultas de solo lectura, mejorando el rendimiento y reduciendo el consumo de memoria.

### 1.5 Procedimientos almacenados

Los **procedimientos almacenados** y funciones se ejecutan directamente dentro del motor de base de datos, evitando transferir grandes volúmenes de datos entre la BD y la aplicación Java.

#### Definición en PostgreSQL (`PL/pgSQL`)

```sql
CREATE OR REPLACE PROCEDURE aplicar_descuento_categoria(
    p_categoria_id BIGINT,
    p_porcentaje NUMERIC
)
LANGUAGE plpgsql
AS $$
BEGIN
    UPDATE productos
    SET precio = precio * (1 - p_porcentaje / 100.0)
    WHERE categoria_id = p_categoria_id;
END;
$$;
```

#### Invocación desde Spring Data JPA (`@Procedure`)

```java
public interface ProductoRepository extends JpaRepository<Producto, Long> {

    @Procedure(procedureName = "aplicar_descuento_categoria")
    void aplicarDescuento(@Param("p_categoria_id") Long categoriaId,
                          @Param("p_porcentaje") BigDecimal porcentaje);
}
```

### 1.6 Hibernate a fondo — Decisiones de mapeo, dueño de relación y ciclo de vida

#### Ciclo de vida de una entidad JPA
1. **Transient (Transitoria):** Instanciada con `new`, aún no asociada al `PersistenceContext` ni tiene fila en BD.
2. **Managed / Persistent (Gestionada):** Asociada al `EntityManager` dentro de una transacción activa. Cualquier cambio en sus atributos se sincroniza automáticamente con la BD al hacer *flush/commit* (**Dirty Checking**).
3. **Detached (Desacoplada):** Tuvo representación en BD, pero la transacción terminó. Acceder a una asociación `LAZY` no inicializada en este estado lanza **`LazyInitializationException`**.
4. **Removed (Eliminada):** Marcada con `delete()` / `remove()` para ejecutar un `DELETE` al hacer *commit*.

#### Dueño de la relación (`@JoinColumn`), `CascadeType.ALL` y `orphanRemoval`
* **¿Dónde va `@JoinColumn`?** En una relación bidireccional `@OneToMany` / `@ManyToOne` (por ejemplo, `Pedido` `1:N` `LineaPedido` o `Categoria` `1:N` `Producto`), `@JoinColumn(name = "pedido_id")` va siempre en el **lado N** (`LineaPedido` / `Producto`), porque es la tabla que contiene físicamente la clave foránea y actúa como **dueña de la relación**. El lado 1 lleva `mappedBy`.
* **Diferencia entre `CascadeType.ALL` y `orphanRemoval = true`:**
  * `CascadeType.ALL` propaga operaciones desde el padre hacia los hijos (ej. si borras el `Pedido` padre, se borran sus líneas).
  * `orphanRemoval = true` actúa cuando el `Pedido` **sigue existiendo**, pero eliminas una `LineaPedido` de su colección en memoria (`pedido.getLineas().remove(linea)`): al quedar huérfana, Hibernate ejecuta un `DELETE` sobre esa `LineaPedido` al hacer *commit* sin borrar el `Pedido`.

```java
@Entity
@Table(name = "pedidos")
public class Pedido {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Siempre LAZY en @ManyToOne para evitar cargar relaciones innecesarias
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cliente_id") // Pedido tiene la FK cliente_id (dueño de esta relación)
    private Cliente cliente;

    // Lado inverso (mappedBy): si se quita una línea de la lista, orphanRemoval la borra en BD
    @OneToMany(mappedBy = "pedido", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<LineaPedido> lineas = new ArrayList<>();

    public void addLinea(LineaPedido linea) {
        lineas.add(linea);
        linea.setPedido(this);
    }

    public void removeLinea(LineaPedido linea) {
        lineas.remove(linea);
        linea.setPedido(null);
    }
}
```

### 1.7 Consultas dinámicas — Specifications y paginación

Cuando un endpoint REST admite múltiples filtros opcionales (`?nombre=teclado&precioMin=50&page=0&size=10`), usamos **`JpaSpecificationExecutor`** junto con **`Pageable`** para filtrar, ordenar y paginar directamente en SQL.

* **¿Qué hace `page.map(this::toResponse)`?** La consulta SQL ya devuelve `Page<Producto>` paginado (`LIMIT` / `OFFSET` + metadatos `totalElements`, `totalPages`, etc.). Llamar a `.map(this::toResponse)` convierte cada entidad de esa página en su DTO (`Page<ProductoResponse>`) **manteniendo intacta toda la paginación**.

```java
// 1. El repositorio extiende JpaSpecificationExecutor
public interface ProductoRepository extends JpaRepository<Producto, Long>,
                                            JpaSpecificationExecutor<Producto> {
}

// 2. Clase fábrica de Specifications reutilizables
public final class ProductoSpecs {

    private ProductoSpecs() {}

    public static Specification<Producto> nombreContiene(String texto) {
        if (texto == null || texto.isBlank()) {
            return Specification.unrestricted(); // No aplica restricción si el filtro viene vacío
        }
        return (root, query, cb) ->
            cb.like(cb.lower(root.get("nombre")), "%" + texto.toLowerCase() + "%");
    }

    public static Specification<Producto> precioMayorOIgual(BigDecimal min) {
        if (min == null) {
            return Specification.unrestricted();
        }
        return (root, query, cb) -> cb.greaterThanOrEqualTo(root.get("precio"), min);
    }

    public static Specification<Producto> deCategoria(Long categoriaId) {
        if (categoriaId == null) {
            return Specification.unrestricted();
        }
        return (root, query, cb) -> cb.equal(root.get("categoria").get("id"), categoriaId);
    }
}

// 3. Combinación dinámica + Paginación mapeada a DTO en el Servicio
@Transactional(readOnly = true)
public Page<ProductoResponse> buscarFiltrado(String nombre, BigDecimal precioMin, Long catId, Pageable pageable) {
    Specification<Producto> spec = Specification
        .where(ProductoSpecs.nombreContiene(nombre))
        .and(ProductoSpecs.precioMayorOIgual(precioMin))
        .and(ProductoSpecs.deCategoria(catId));

    return productoRepository.findAll(spec, pageable)
        .map(this::toResponse); // Convierte Page<Producto> -> Page<ProductoResponse>
}
```

### 1.8 Consultas JPQL, proyecciones DTO y propagación de transacciones

**JPQL (Java Persistence Query Language)** consulta sobre **entidades y atributos Java**, no sobre nombres de tablas ni columnas SQL.

* **Proyección directa a DTO (`SELECT new ...`):** Para que JPQL instancie directamente un DTO sin cargar entidades completas, la clase o `record` DTO debe tener un **constructor público cuyos tipos y orden de parámetros coincidan exactamente** con las expresiones del `SELECT new`.

```java
// DTO para proyección JPQL
public record ResumenVentasDTO(String nombreCliente, Long totalPedidos, BigDecimal importeTotal) {}

public interface PedidoRepository extends JpaRepository<Pedido, Long> {

    // JOIN FETCH resuelve el problema N+1 trayendo pedido y cliente en 1 sola consulta SQL
    @Query("""
        SELECT p FROM Pedido p
        JOIN FETCH p.cliente c
        WHERE c.email = :email AND p.fecha >= :desde
        ORDER BY p.fecha DESC
        """)
    List<Pedido> buscarPedidosConCliente(@Param("email") String email,
                                         @Param("desde") LocalDateTime desde);

    // Proyección directa a DTO (requiere constructor/record con (String, Long, BigDecimal))
    @Query("""
        SELECT new com.ejemplo.dto.ResumenVentasDTO(c.nombre, COUNT(p), SUM(p.total))
        FROM Pedido p JOIN p.cliente c
        GROUP BY c.nombre
        """)
    List<ResumenVentasDTO> obtenerResumenPorCliente();

    // Consultas de actualización/borrado masivo requieren @Modifying y @Transactional
    @Modifying(clearAutomatically = true)
    @Transactional
    @Query("UPDATE Pedido p SET p.estado = 'CANCELADO' WHERE p.estado = 'PENDIENTE' AND p.fecha < :limite")
    int cancelarPedidosCaducados(@Param("limite") LocalDateTime limite);
}
```

#### Propagación y rollback en `@Transactional`
* **`Propagation.REQUIRED` (por defecto):** Si ya existe una transacción activa, se une a ella; si la transacción hace *rollback*, revierte todo junto.
* **`Propagation.REQUIRES_NEW`:** Suspende la transacción actual y abre una **transacción física independiente** en BD. Es imprescindible cuando quieres guardar un registro (por ejemplo, un **log de auditoría**) que **debe persistirse incluso si la transacción principal que lo invocó falla y hace *rollback***.
* **`rollbackFor = Exception.class`:** Por defecto Spring solo hace *rollback* ante excepciones *unchecked* (`RuntimeException`); con este parámetro también revierte ante excepciones *checked*.

---

## Tema 2 — Bases de Datos Objeto-Relacionales

### 2.1 Persistencia de objetos con JSONB

PostgreSQL permite combinar la integridad relacional con la flexibilidad documental mediante el tipo nativo **`JSONB`** (almacenamiento binario descompuesto, mucho más rápido de consultar e indexar que `JSON` texto plano).

En Hibernate 6+ (Spring Boot 3+), basta con anotar el atributo con **`@JdbcTypeCode(SqlTypes.JSON)`**:

```java
// Objeto complejo / semiestructurado que se guardará dentro de la columna JSONB
public record EspecificacionesTecnicas(
    String procesador,
    int ramGb,
    Map<String, String> extras // Ej: {"color": "negro", "garantia": "3 años"}
) {}

@Entity
@Table(name = "equipos")
public class Equipo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String modelo;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb", nullable = false)
    private EspecificacionesTecnicas specs;

    // Getters y setters...
}
```

### 2.2 Consultas sobre JSONB (`@>`, `?`, `->`, `->>`)

PostgreSQL dispone de operadores nativos específicos para navegar y filtrar documentos JSONB, que pueden acelerarse mediante **índices GIN** (`CREATE INDEX idx_equipos_specs ON equipos USING GIN (specs);`):

| Operador PostgreSQL | Qué hace | Tipo devuelto | Ejemplo |
| :--- | :--- | :--- | :--- |
| **`->`** | Extrae un campo/elemento manteniendo tipo JSON | `jsonb` | `specs -> 'extras'` |
| **`->>`** | Extrae un campo/elemento como **texto plano** | `text` | `specs ->> 'gpu'` → `'RTX'` |
| **`@>`** | **Contención:** comprueba si el JSON izquierdo contiene al JSON derecho (usa índice GIN) | `boolean` | `specs @> '{"ramGb": 32}'::jsonb` |
| **`?`** | **Existencia de clave/elemento:** comprueba si existe esa clave de nivel superior en el objeto JSON (o elemento en array) | `boolean` | `specs ? 'gpu'` |

#### Consultas nativas en Spring Data JPA usando operadores JSONB

```java
public interface EquipoRepository extends JpaRepository<Equipo, Long> {

    // 1. Extracción como texto (->>) para comparar valores escalares
    @Query(value = """
        SELECT * FROM equipos
        WHERE specs ->> 'procesador' ILIKE CONCAT('%', :cpu, '%')
          AND CAST(specs ->> 'ramGb' AS INTEGER) >= :ramMinima
        """, nativeQuery = true)
    List<Equipo> buscarPorHardware(@Param("cpu") String cpu,
                                   @Param("ramMinima") int ramMinima);

    // 2. Contención (@>): busca si el JSONB contiene el subdocumento indicado (aprovecha índice GIN)
    @Query(value = "SELECT * FROM equipos WHERE specs @> CAST(:filtroJson AS jsonb)", nativeQuery = true)
    List<Equipo> buscarPorContencionJson(@Param("filtroJson") String filtroJson);

    // 3. Existencia de clave (?): devuelve equipos que tengan definida la clave indicada
    @Query(value = "SELECT * FROM equipos WHERE jsonb_exists(specs, :clave)", nativeQuery = true)
    List<Equipo> buscarConClave(@Param("clave") String clave);
}
```

> **Nota práctica en JPA nativo:** En consultas `@Query(..., nativeQuery = true)` de Hibernate, el carácter `?` puede confundirse con el marcador de parámetros posicionales JDBC (`?1`), por lo que en Spring Data JPA se suele usar la función equivalente `jsonb_exists(specs, :clave)` o escapar `\\?`.

### 2.3 Bases de datos orientadas a objetos (BDOO)

A diferencia de los ORM (que traducen objetos Java a tablas relacionales resolviendo el **desfase objeto-relacional** o *impedance mismatch*), una **Base de Datos Orientada a Objetos (BDOO)** almacena directamente los objetos tal como existen en memoria: con su **identidad única (OID)**, herencia, encapsulación y referencias directas entre objetos sin generar tablas intermedias ni claves foráneas SQL.

| Característica | BDR + ORM (PostgreSQL + Hibernate) | BDOO Pura (ej. ObjectDB, db4o) |
| :--- | :--- | :--- |
| **Unidad de almacenamiento** | Filas en tablas (esquema rígido). | Objetos completos con su grafo de referencias. |
| **Identidad** | Clave primaria (`@Id`). | Identificador de objeto (OID) inmutable generado por la BD. |
| **Relaciones** | Claves foráneas (`@JoinColumn`) y `JOIN`. | Referencias directas entre objetos dentro del grafo persistente. |
| **Consultas** | SQL / JPQL. | JPQL / OQL (Object Query Language) navegando referencias. |

#### Ejemplo práctico con ObjectDB (API estándar JPA sobre BDOO pura)

```java
// En ObjectDB no hacen falta tablas previas ni DDL: la entidad se persiste directamente como objeto
@Entity
public class Autor {
    @Id @GeneratedValue
    private long id;
    private String nombre;

    // Relación almacenada como referencia directa de objetos (sin tabla intermedia ni FK SQL)
    @OneToMany(cascade = CascadeType.ALL)
    private List<Libro> libros = new ArrayList<>();
}

// Uso mediante EntityManager estándar de JPA
EntityManagerFactory emf = Persistence.createEntityManagerFactory("objectdb:biblioteca.odb");
EntityManager em = emf.createEntityManager();

em.getTransaction().begin();
Autor autor = new Autor("Brandon Sanderson");
autor.getLibros().add(new Libro("El camino de los reyes"));
em.persist(autor); // Guarda el grafo completo de objetos directamente en el archivo .odb con su OID
em.getTransaction().commit();

// Consulta navegando por el grafo de objetos
TypedQuery<Autor> query = em.createQuery(
    "SELECT a FROM Autor a WHERE a.nombre LIKE '%Sanderson%'", Autor.class);
List<Autor> resultados = query.getResultList();
```

---

## Chuleta Rápida de Anotaciones y Patrones

| Área | Anotación / Clase | Propósito clave |
| :--- | :--- | :--- |
| **REST & DTOs** | `@RestController` / `record` / `@Valid` | Expone operaciones CRUD usando DTOs inmutables y validados. |
| **Transacciones** | `@Transactional(readOnly = true)` | Delimita atomicidad, optimiza lecturas y permite *Dirty Checking* en escritura. |
| **Propagación** | `Propagation.REQUIRES_NEW` | Abre una transacción independiente (ej. logs de auditoría que sobreviven a un *rollback*). |
| **Mapeo JPA** | `@ManyToOne(fetch = FetchType.LAZY)` + `@JoinColumn` | Evita cargas ansiosas (N+1) y marca el lado dueño (donde está la FK). |
| **Composición** | `orphanRemoval = true` | Borra en BD los hijos eliminados de la colección del padre aunque el padre siga vivo. |
| **Consultas** | `@Query("... JOIN FETCH ...")` / `SELECT new` | Evita el problema N+1 o proyecta directamente a DTOs con constructor coincidente. |
| **Filtros** | `Specification<T>` + `Pageable` | Construye consultas dinámicas (`Specification.unrestricted()`) y `Page<DTO>`. |
| **Procedimientos** | `@Procedure(procedureName = "...")` | Invoca procedimientos almacenados de la BD desde el `Repository`. |
| **JSONB** | `@JdbcTypeCode(SqlTypes.JSON)` / `@>` / `->>` / `?` | Mapea objetos a `jsonb` y consulta por contención (`@>`), texto (`->>`) o clave (`?`). |
| **BDOO** | `EntityManager` + `objectdb:*.odb` | Persiste grafos de objetos directamente con su OID sin tablas ni FKs SQL. |