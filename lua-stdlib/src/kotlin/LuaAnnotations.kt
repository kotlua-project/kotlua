package kotlin.lua

/**
 * Marks a function as returning multiple Lua values directly (`return a, b, ...`)
 * instead of allocating a wrapper object.
 *
 * The annotated function must have a return type with a primary constructor taking
 * at least two parameters and corresponding `component1`..`componentN` functions
 * (such as [Pair], [Triple], or a `data class`).
 *
 * ```kotlin
 * @LuaMultiReturn
 * fun divMod(a: Int, b: Int): Pair<Int, Int> = Pair(a / b, a % b)
 * // Compiles to: return math.floor(a / b), a % b
 *
 * val (q, r) = divMod(10, 3)
 * // Compiles to: local q, r = _M.divMod(10, 3)
 * ```
 *
 * - Inside the annotated function, `return Constructor(...)`, `return a to b`, `if`/`when`
 *   branches, and tail calls to another `@LuaMultiReturn` function are lowered to native
 *   Lua multi-value `return`.
 * - At call sites, immediate destructuring (`val (a, b) = fn()`) lowers directly to
 *   `local a, b = fn()` without intermediate allocations.
 * - If the return value is used as a single object (`val p = fn()`), the compiler packs
 *   the multiple return values into a Lua table and reconstructs the wrapper instance.
 */
@Retention(AnnotationRetention.BINARY)
@Target(AnnotationTarget.FUNCTION)
public annotation class LuaMultiReturn

/**
 * Binds an `external` declaration to a Lua module or custom Lua import expression.
 *
 * Generates a module-local (`local`) binding at the top of the compiled Lua file
 * without polluting Lua's global environment (`_G`).
 *
 * ```kotlin
 * @LuaImport(module = "lpeg")
 * external object Lpeg {
 *     fun match(pattern: dynamic, subject: String): Int?
 * }
 * // Generates: local Lpeg = require("lpeg")
 *
 * @LuaImport(code = "require('socket').tcp")
 * external fun createTcpSocket(): dynamic
 * // Generates: local createTcpSocket = require('socket').tcp
 * ```
 *
 * Either [module] or [code] must be non-empty:
 * - **[module]**: emits `require("<module>")`.
 *   - On an `external class` or `external object`, binds the module table directly
 *     (`local Foo = require("<module>")`).
 *   - On a top-level `external` function or property, shares a cached module variable
 *     and accesses the member by its effective Lua name (see [LuaName]).
 * - **[code]**: parses the given Lua expression at compile time and binds it to a
 *   module-local variable (`local name = <code>`).
 *
 * @property module Lua module name passed to `require(...)`.
 * @property code Arbitrary Lua expression evaluated once at module load time.
 */
@Retention(AnnotationRetention.BINARY)
@Target(AnnotationTarget.CLASS, AnnotationTarget.FUNCTION, AnnotationTarget.PROPERTY)
public annotation class LuaImport(
    val module: String = "",
    val code: String = "",
)

/**
 * Marks a top-level `external` declaration as residing in Lua's global scope (`_G`),
 * such as built-in globals (`print`, `math`, `string`, `table`, `os`, `coroutine`).
 *
 * Unlike [LuaImport], no `require(...)` or `local` binding is generated; the compiler
 * references the global name (or the name specified via [LuaName]) directly.
 *
 * ```kotlin
 * @LuaGlobal
 * external fun print(value: Any?)
 *
 * @LuaGlobal
 * @LuaName("math")
 * external object LuaMath {
 *     fun floor(x: Double): Int
 * }
 * // LuaMath.floor(3.7) -> math.floor(3.7)
 * ```
 */
@Retention(AnnotationRetention.BINARY)
@Target(AnnotationTarget.CLASS, AnnotationTarget.FUNCTION, AnnotationTarget.PROPERTY)
public annotation class LuaGlobal

/**
 * Overrides the Lua identifier or member name used when emitting or calling an
 * `external` declaration.
 *
 * ```kotlin
 * @LuaImport(module = "http")
 * external class HttpClient {
 *     @LuaName("new")
 *     constructor(host: String)
 *     // HttpClient("localhost") -> HttpClient.new("localhost")
 *
 *     @LuaName("get_status")
 *     fun getStatus(): Int
 *     // client.getStatus() -> client:get_status()
 * }
 * ```
 *
 * - On an `external` class, object, function, or property (including `get`/`set`
 *   accessors), replaces the Kotlin declaration name with [name] in generated Lua.
 *   If [name] is not a valid Lua identifier, bracket indexing (`obj["..."]`) is used
 *   automatically for member/property access.
 * - On an `external` constructor, emits a factory method call `ClassName.<name>(...)`
 *   instead of calling `ClassName(...)` directly.
 *
 * @property name Exact Lua name to use.
 */
@Retention(AnnotationRetention.BINARY)
@Target(
    AnnotationTarget.CLASS,
    AnnotationTarget.FUNCTION,
    AnnotationTarget.PROPERTY,
    AnnotationTarget.PROPERTY_GETTER,
    AnnotationTarget.PROPERTY_SETTER,
    AnnotationTarget.CONSTRUCTOR,
)
public annotation class LuaName(
    val name: String,
)

/**
 * Forces calls to an `external` member function to use Lua method-call syntax (`receiver:method(args)`),
 * passing `receiver` as the implicit `self` argument.
 *
 * ```kotlin
 * @LuaGlobal
 * @LuaName("my_singleton")
 * external object MySingleton {
 *     @LuaMethod
 *     fun reset()
 * }
 * // MySingleton.reset() -> my_singleton:reset()
 * ```
 *
 * By default, member functions of `external class` / `external interface` already use
 * colon syntax, while members of `external object` use dot syntax (`Obj.fn(args)`).
 * Use `@LuaMethod` on `external object` functions that expect `self` as their first parameter.
 *
 * If the effective Lua name is not a valid identifier, the compiler emits
 * `receiver["name"](receiver, args)`.
 */
@Retention(AnnotationRetention.BINARY)
@Target(AnnotationTarget.FUNCTION)
public annotation class LuaMethod

/**
 * Forces calls to an `external` member function to use Lua plain function-call syntax
 * (`receiver.fn(args)`), without passing `receiver` as `self`.
 *
 * ```kotlin
 * @LuaImport(module = "widget")
 * external class Widget {
 *     @LuaFunction
 *     fun version(): String
 * }
 * // widget.version() -> widget.version()
 * ```
 *
 * By default, members of `external object` already use dot syntax, while members of
 * `external class` / `external interface` use colon syntax (`receiver:method(args)`).
 * Use `@LuaFunction` on `external class` / `external interface` functions that do not
 * take a `self` parameter in Lua.
 */
@Retention(AnnotationRetention.BINARY)
@Target(AnnotationTarget.FUNCTION)
public annotation class LuaFunction
