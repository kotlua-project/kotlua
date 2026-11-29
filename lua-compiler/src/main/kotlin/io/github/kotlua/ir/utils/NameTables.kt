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
package io.github.kotlua.ir.utils

import org.jetbrains.kotlin.descriptors.DescriptorVisibilities
import org.jetbrains.kotlin.ir.declarations.IrConstructor
import org.jetbrains.kotlin.ir.declarations.IrDeclarationOrigin
import org.jetbrains.kotlin.ir.declarations.IrDeclarationWithName
import org.jetbrains.kotlin.ir.declarations.IrFile
import org.jetbrains.kotlin.ir.declarations.IrFunction
import org.jetbrains.kotlin.ir.declarations.IrParameterKind
import org.jetbrains.kotlin.ir.declarations.IrSimpleFunction
import org.jetbrains.kotlin.ir.symbols.IrClassSymbol
import org.jetbrains.kotlin.ir.symbols.IrClassifierSymbol
import org.jetbrains.kotlin.ir.symbols.IrScriptSymbol
import org.jetbrains.kotlin.ir.symbols.IrTypeParameterSymbol
import org.jetbrains.kotlin.ir.types.IrDynamicType
import org.jetbrains.kotlin.ir.types.IrErrorType
import org.jetbrains.kotlin.ir.types.IrSimpleType
import org.jetbrains.kotlin.ir.types.IrStarProjection
import org.jetbrains.kotlin.ir.types.IrType
import org.jetbrains.kotlin.ir.types.IrTypeArgument
import org.jetbrains.kotlin.ir.types.IrTypeProjection
import org.jetbrains.kotlin.ir.types.SimpleTypeNullability
import org.jetbrains.kotlin.ir.types.isNullableAny
import org.jetbrains.kotlin.ir.types.isUnit
import org.jetbrains.kotlin.ir.util.fqNameWhenAvailable
import org.jetbrains.kotlin.ir.util.getPackageFragment
import org.jetbrains.kotlin.ir.util.nonDispatchParameters
import org.jetbrains.kotlin.ir.util.parentClassOrNull
import org.jetbrains.kotlin.ir.util.resolveFakeOverride
import org.jetbrains.kotlin.ir.util.superTypes
import org.jetbrains.kotlin.types.Variance
import org.jetbrains.kotlin.util.OperatorNameConventions
import kotlin.math.abs

private const val RESERVED_MEMBER_NAME_SUFFIX = "_k"

private fun IrType.asSignatureString(): String =
    when (this) {
        is IrErrorType -> {
            "\$ErrorType\$"
        }

        is IrDynamicType -> {
            "dynamic"
        }

        is IrSimpleType -> {
            buildString {
                append(classifier.asSignatureString())
                when (nullability) {
                    SimpleTypeNullability.MARKED_NULLABLE -> {
                        append("?")
                    }

                    SimpleTypeNullability.NOT_SPECIFIED -> {
                        Unit
                    }

                    SimpleTypeNullability.DEFINITELY_NOT_NULL -> {
                        if (classifier is IrTypeParameterSymbol) append(" & Any")
                    }
                }
                if (arguments.isNotEmpty()) {
                    arguments.joinTo(this, separator = ",", prefix = "<", postfix = ">") { it.asSignatureString() }
                }
            }
        }
    }

private fun IrTypeArgument.asSignatureString(): String =
    when (this) {
        is IrStarProjection -> "*"
        is IrTypeProjection -> variance.label + (if (variance != Variance.INVARIANT) " " else "") + type.asSignatureString()
    }

private fun IrClassifierSymbol.asSignatureString(): String =
    when (this) {
        is IrTypeParameterSymbol -> owner.name.asString()
        is IrScriptSymbol -> "<script>"
        is IrClassSymbol -> owner.fqNameWhenAvailable?.asString() ?: owner.name.asString()
    }

private fun List<IrType>.joinTypes(): String {
    if (isEmpty()) return ""
    return joinToString("$", "$") { it.asSignatureString() }
}

fun IrDeclarationWithName.nameIfPropertyAccessor(): String? {
    if (this !is IrSimpleFunction) return null
    val property = correspondingPropertySymbol?.owner ?: return null
    val propName = property.name.asString()
    val prefix =
        when (this) {
            property.getter -> "get_"
            property.setter -> "set_"
            else -> return null
        }
    return prefix + propName
}

fun calculateLuaFunctionSignature(declaration: IrFunction): String {
    val nameBuilder = StringBuilder()
    val declarationName = declaration.nameIfPropertyAccessor() ?: declaration.name.asString()

    nameBuilder.append(declarationName)

    if (declaration.visibility == DescriptorVisibilities.INTERNAL && declaration.parentClassOrNull != null) {
        val containingModule = (declaration.getPackageFragment() as? IrFile)?.module
        if (containingModule != null) {
            nameBuilder.append("_\$m_").append(containingModule.name.asString())
        }
    }
    if ((declaration.visibility == DescriptorVisibilities.PRIVATE || declaration.visibility == DescriptorVisibilities.PRIVATE_TO_THIS) &&
        declaration.parentClassOrNull != null
    ) {
        val ownerClass = declaration.parentClassOrNull!!
        val ownerId = ownerClass.fqNameWhenAvailable?.asString() ?: ownerClass.name.asString()
        nameBuilder.append("_\$p_").append(ownerId)
    }

    if (declaration.typeParameters.isNotEmpty()) {
        nameBuilder.append("_\$t")
        for (typeParam in declaration.typeParameters) {
            nameBuilder.append("_").append(typeParam.name.asString()).append(typeParam.superTypes.joinTypes())
        }
    }

    for (parameter in declaration.parameters) {
        when (parameter.kind) {
            IrParameterKind.DispatchReceiver -> continue
            IrParameterKind.ExtensionReceiver -> nameBuilder.append("_r$")
            IrParameterKind.Context -> nameBuilder.append("_c$")
            IrParameterKind.Regular -> nameBuilder.append("_")
        }
        nameBuilder.append(parameter.type.asSignatureString())
        nameBuilder.append(parameter.type.superTypes().joinTypes())
    }

    if (declaration.returnType.isUnit()) {
        nameBuilder.append("_ret\$Unit")
    }

    val signatureHash = abs(nameBuilder.toString().hashCode()).toString(Character.MAX_RADIX)
    val sanitizedName = makeValidLuaIdentifier(declarationName)
    return "${sanitizedName}_${signatureHash}$RESERVED_MEMBER_NAME_SUFFIX"
}

internal fun IrSimpleFunction.isMethodOfAny(): Boolean =
    dispatchReceiverParameter != null &&
        when (name) {
            OperatorNameConventions.TO_STRING -> {
                nonDispatchParameters.isEmpty()
            }

            OperatorNameConventions.HASH_CODE -> {
                nonDispatchParameters.isEmpty()
            }

            OperatorNameConventions.EQUALS -> {
                nonDispatchParameters.size == 1 && nonDispatchParameters[0].type.isNullableAny()
            }

            else -> {
                false
            }
        }

fun luaFunctionSignature(declaration: IrFunction): String {
    require(declaration.dispatchReceiverParameter != null) {
        "Member function '${declaration.name}' must have dispatchReceiverParameter"
    }
    val targetDeclaration = (declaration as? IrSimpleFunction)?.resolveFakeOverride() ?: declaration
    if (targetDeclaration is IrSimpleFunction) {
        if (targetDeclaration.origin == IrDeclarationOrigin.BRIDGE && targetDeclaration.overriddenSymbols.isNotEmpty()) {
            return luaFunctionSignature(targetDeclaration.overriddenSymbols.first().owner)
        }
        if (targetDeclaration.isMethodOfAny() || targetDeclaration.isComparableCompareTo()) {
            return "${targetDeclaration.name.asString()}_k"
        }
    }
    return calculateLuaFunctionSignature(targetDeclaration)
}

fun calculateLuaConstructorSignature(constructor: IrConstructor): String {
    val nameBuilder = StringBuilder("_ctor")
    for (parameter in constructor.parameters) {
        nameBuilder.append("_").append(parameter.type.asSignatureString())
    }
    val hash = abs(nameBuilder.toString().hashCode()).toString(Character.MAX_RADIX)
    return "_ctor_$hash"
}

internal fun IrSimpleFunction.isComparableCompareTo(): Boolean {
    if (name != OperatorNameConventions.COMPARE_TO) return false
    if (dispatchReceiverParameter == null || nonDispatchParameters.size != 1) return false
    if (parentClassOrNull?.fqNameWhenAvailable?.asString() == "kotlin.Comparable") return true
    return overriddenSymbols.any { it.owner.isComparableCompareTo() }
}
