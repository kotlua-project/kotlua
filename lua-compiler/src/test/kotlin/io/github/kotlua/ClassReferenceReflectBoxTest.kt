/*
 * Copyright 2026 The kotlua Authors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package io.github.kotlua

import org.junit.jupiter.api.Disabled
import org.junit.jupiter.api.Test

class ClassReferenceReflectBoxTest : AbstractKotluaTest() {
    @Test
    @Disabled
    fun `class literal passed as function argument and compared for equality`() {
        assertBoxOk(
            """
            import kotlin.reflect.KClass

            class Alpha
            class Beta
            interface Marker

            fun describe(cls: KClass<*>): String = when (cls) {
                Alpha::class -> "alpha"
                Beta::class -> "beta"
                Marker::class -> "marker"
                else -> "other"
            }

            fun box(): String {
                val a1: KClass<*> = Alpha::class
                val a2: KClass<Alpha> = Alpha::class
                if (a1 != a2) return "FAIL: Alpha::class != Alpha::class"
                if (a1 == Beta::class) return "FAIL: Alpha::class == Beta::class"
                if (a1.hashCode() != a2.hashCode()) return "FAIL: hashCode mismatch"

                if (describe(Alpha::class) != "alpha") return "FAIL: describe Alpha"
                if (describe(Beta::class) != "beta") return "FAIL: describe Beta"
                if (describe(Marker::class) != "marker") return "FAIL: describe Marker"
                return "OK"
            }
            """.trimIndent(),
        )
    }

    @Test
    @Disabled
    fun `bound class reference returns runtime class of polymorphic instance`() {
        assertBoxOk(
            """
            import kotlin.reflect.KClass

            open class Animal
            class Dog : Animal()
            class Cat : Animal()

            fun getRuntimeClass(a: Animal): KClass<out Animal> = a::class

            fun box(): String {
                val dogAsAnimal: Animal = Dog()
                val catAsAnimal: Animal = Cat()

                if (dogAsAnimal::class != Dog::class) return "FAIL: dog::class != Dog::class"
                if (dogAsAnimal::class == Animal::class) return "FAIL: dog::class == Animal::class"
                if (getRuntimeClass(catAsAnimal) != Cat::class) return "FAIL: cat::class != Cat::class"
                if (dogAsAnimal::class == catAsAnimal::class) return "FAIL: dog::class == cat::class"
                return "OK"
            }
            """.trimIndent(),
        )
    }

    @Test
    @Disabled
    fun `KClass simpleName and qualifiedName for classes objects and interfaces`() {
        assertBoxOk(
            """
            class TopLevelClass {
                class NestedClass
            }

            object SingletonObj
            interface SomeInterface

            fun box(): String {
                if (TopLevelClass::class.simpleName != "TopLevelClass") {
                    return "FAIL: TopLevelClass simpleName=${'$'}{TopLevelClass::class.simpleName}"
                }
                if (TopLevelClass.NestedClass::class.simpleName != "NestedClass") {
                    return "FAIL: NestedClass simpleName=${'$'}{TopLevelClass.NestedClass::class.simpleName}"
                }
                if (SingletonObj::class.simpleName != "SingletonObj") {
                    return "FAIL: SingletonObj simpleName=${'$'}{SingletonObj::class.simpleName}"
                }
                if (SomeInterface::class.simpleName != "SomeInterface") {
                    return "FAIL: SomeInterface simpleName=${'$'}{SomeInterface::class.simpleName}"
                }

                val qName = TopLevelClass.NestedClass::class.qualifiedName
                if (qName != "TopLevelClass.NestedClass") {
                    return "FAIL: NestedClass qualifiedName=${'$'}qName"
                }

                val obj: Any = SingletonObj
                if (obj::class.simpleName != "SingletonObj") {
                    return "FAIL: runtime SingletonObj simpleName=${'$'}{obj::class.simpleName}"
                }
                return "OK"
            }
            """.trimIndent(),
        )
    }

    @Test
    @Disabled
    fun `KClass isInstance checks class hierarchy interfaces and null`() {
        assertBoxOk(
            """
            import kotlin.reflect.KClass

            interface Named
            open class Base : Named
            class Derived : Base()
            class Unrelated

            fun checkInstance(cls: KClass<*>, value: Any?): Boolean = cls.isInstance(value)

            fun box(): String {
                val d = Derived()
                val u = Unrelated()

                if (!Derived::class.isInstance(d)) return "FAIL: Derived.isInstance(d)"
                if (!Base::class.isInstance(d)) return "FAIL: Base.isInstance(d)"
                if (!Named::class.isInstance(d)) return "FAIL: Named.isInstance(d)"
                if (!Any::class.isInstance(d)) return "FAIL: Any.isInstance(d)"

                if (Derived::class.isInstance(Base())) return "FAIL: Derived.isInstance(Base)"
                if (checkInstance(Base::class, u)) return "FAIL: Base.isInstance(Unrelated)"
                if (Base::class.isInstance(null)) return "FAIL: Base.isInstance(null)"
                if (Any::class.isInstance(null)) return "FAIL: Any.isInstance(null)"
                return "OK"
            }
            """.trimIndent(),
        )
    }

    @Test
    @Disabled
    fun `reified type parameter class reference`() {
        assertBoxOk(
            """
            import kotlin.reflect.KClass

            class BoxedA
            class BoxedB

            inline fun <reified T : Any> classOf(): KClass<T> = T::class

            inline fun <reified T : Any> filterByType(items: List<Any>): List<T> {
                val out = ArrayList<T>()
                for (item in items) {
                    if (T::class.isInstance(item)) {
                        @Suppress("UNCHECKED_CAST")
                        out.add(item as T)
                    }
                }
                return out
            }

            fun box(): String {
                if (classOf<BoxedA>() != BoxedA::class) return "FAIL: classOf<BoxedA>"
                if (classOf<BoxedB>() == BoxedA::class) return "FAIL: classOf<BoxedB> == BoxedA"

                val items = listOf(BoxedA(), BoxedB(), BoxedA(), "hello")
                val onlyA = filterByType<BoxedA>(items)
                if (onlyA.size != 2) return "FAIL: expected 2 BoxedA, got ${'$'}{onlyA.size}"
                return "OK"
            }
            """.trimIndent(),
        )
    }

    @Test
    @Disabled
    fun `class references for built-in types and primitives`() {
        assertBoxOk(
            """
            fun box(): String {
                val s: Any = "abc"
                val i: Any = 42
                val b: Any = true

                if (s::class != String::class) return "FAIL: s::class != String::class"
                if (i::class != Int::class) return "FAIL: i::class != Int::class"
                if (b::class != Boolean::class) return "FAIL: b::class != Boolean::class"

                if (!String::class.isInstance(s)) return "FAIL: String.isInstance(s)"
                if (!Int::class.isInstance(i)) return "FAIL: Int.isInstance(i)"
                if (Int::class.isInstance(s)) return "FAIL: Int.isInstance(s)"

                if (String::class.simpleName != "String") return "FAIL: String name=${'$'}{String::class.simpleName}"
                if (Int::class.simpleName != "Int") return "FAIL: Int name=${'$'}{Int::class.simpleName}"
                return "OK"
            }
            """.trimIndent(),
        )
    }

    @Test
    @Disabled
    fun `bound class reference evaluates receiver expression once and works as map key`() {
        assertBoxOk(
            """
            import kotlin.reflect.KClass

            class Item(val id: Int)

            fun box(): String {
                var evalCount = 0
                fun nextItem(): Item {
                    evalCount++
                    return Item(evalCount)
                }

                val cls = nextItem()::class
                if (evalCount != 1) return "FAIL: evalCount=${'$'}evalCount"
                if (cls != Item::class) return "FAIL: cls != Item::class"

                val map = HashMap<KClass<*>, String>()
                map[Item::class] = "item"
                map[String::class] = "str"
                if (map[cls] != "item") return "FAIL: map lookup by KClass failed"
                return "OK"
            }
            """.trimIndent(),
        )
    }

    @Test
    @Disabled
    fun `anonymous object class reference`() {
        assertBoxOk(
            """
            interface Greeter {
                fun greet(): String
            }

            fun box(): String {
                val g1: Greeter = object : Greeter {
                    override fun greet(): String = "hi"
                }
                val g2: Greeter = object : Greeter {
                    override fun greet(): String = "yo"
                }
                if (g1::class != g1::class) return "FAIL: g1::class != g1::class"
                if (g1::class == g2::class) return "FAIL: distinct anonymous classes equal"
                if (!g1::class.isInstance(g1)) return "FAIL: isInstance(g1)"
                if (g1::class.isInstance(g2)) return "FAIL: g1::class.isInstance(g2)"
                if (g1::class.simpleName != null) return "FAIL: anonymous simpleName should be null, got ${'$'}{g1::class.simpleName}"
                return "OK"
            }
            """.trimIndent(),
        )
    }
}
