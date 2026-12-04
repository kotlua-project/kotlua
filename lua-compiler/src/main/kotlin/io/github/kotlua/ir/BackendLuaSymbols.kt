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
package io.github.kotlua.ir

import io.github.kotlua.cli.compiler.LuaBitwiseMode
import io.github.kotlua.cli.compiler.LuaInteger64Mode
import io.github.kotlua.name.LuaStandardClassIds
import org.jetbrains.kotlin.backend.common.ir.BackendKlibSymbols
import org.jetbrains.kotlin.builtins.PrimitiveType
import org.jetbrains.kotlin.ir.IrBuiltIns
import org.jetbrains.kotlin.ir.backend.js.ReflectionSymbols
import org.jetbrains.kotlin.ir.classSymbol
import org.jetbrains.kotlin.ir.declarations.StageController
import org.jetbrains.kotlin.ir.expressions.IrCall
import org.jetbrains.kotlin.ir.functionSymbol
import org.jetbrains.kotlin.ir.functionSymbolAssociatedBy
import org.jetbrains.kotlin.ir.getterSymbol
import org.jetbrains.kotlin.ir.setterSymbol
import org.jetbrains.kotlin.ir.symbols.IrClassSymbol
import org.jetbrains.kotlin.ir.symbols.IrSimpleFunctionSymbol
import org.jetbrains.kotlin.ir.types.IrType
import org.jetbrains.kotlin.ir.util.hasShape
import org.jetbrains.kotlin.name.*

@Suppress("RedundantInnerClassModifier")
class BackendLuaSymbols(
    irBuiltIns: IrBuiltIns,
    private val stageController: StageController,
) : BackendKlibSymbols(irBuiltIns),
    PreSerializationLuaSymbols by PreSerializationLuaSymbols.Impl(irBuiltIns) {
    override val stringBuilder: IrClassSymbol by lazy {
        LuaClassIds.StringBuilder.classSymbol()
    }

    override val throwNullPointerException: IrSimpleFunctionSymbol by CallableIds.throwNpe.functionSymbol()

    override val throwTypeCastException: IrSimpleFunctionSymbol by CallableIds.throwCce.functionSymbol()

    override val throwKotlinNothingValueException: IrSimpleFunctionSymbol by CallableIds.throwKotlinNothingValueException.functionSymbol()

    override val throwUninitializedPropertyAccessException: IrSimpleFunctionSymbol by CallableIds.throwUninitializedPropertyAccessException
        .functionSymbol()

    override val throwUnsupportedOperationException: IrSimpleFunctionSymbol by CallableIds.throwUnsupportedOperationException
        .functionSymbol()

    val throwIllegalArgumentException: IrSimpleFunctionSymbol by CallableIds.throwIae.functionSymbol()

    override val defaultConstructorMarker: IrClassSymbol = LuaClassIds.DefaultConstructorMarker.classSymbol()

    override val functionAdapter: IrClassSymbol by lazy {
        LuaClassIds.FunctionAdapter.classSymbol()
    }

    val enumEntries: IrClassSymbol = LuaClassIds.EnumEntries.classSymbol()

    val createEnumEntries: IrSimpleFunctionSymbol by CallableIds.createEnumEntries.functionSymbol()

    val enumEntriesIntrinsic: IrSimpleFunctionSymbol by CallableIds.enumEntriesIntrinsic.functionSymbol()

    override val continuationClass: IrClassSymbol = LuaClassIds.Continuation.classSymbol()

    override val coroutineSuspendedGetter: IrSimpleFunctionSymbol by CallableIds.coroutineSuspended.getterSymbol()

    override val getContinuation: IrSimpleFunctionSymbol by LuaCallableIds.getContinuation.functionSymbol()

    override val returnIfSuspended: IrSimpleFunctionSymbol by LuaCallableIds.returnIfSuspended.functionSymbol()

    val coroutineImpl: IrClassSymbol = LuaClassIds.CoroutineImpl.classSymbol()

    val coroutineImplLabelPropertyGetter by CallableIds.coroutineState.getterSymbol()
    val coroutineImplLabelPropertySetter by CallableIds.coroutineState.setterSymbol()
    val coroutineImplResultSymbolGetter by CallableIds.coroutineResult.getterSymbol()
    val coroutineImplExceptionPropertyGetter by CallableIds.coroutineException.getterSymbol()
    val coroutineImplExceptionPropertySetter by CallableIds.coroutineException.setterSymbol()
    val coroutineImplExceptionStatePropertyGetter by CallableIds.coroutineExceptionState.getterSymbol()
    val coroutineImplExceptionStatePropertySetter by CallableIds.coroutineExceptionState.setterSymbol()

    val luaMakeMainContinuation by CallableIds.makeMainContinuation.functionSymbol()

    val primitiveCompanionObjects =
        primitivesWithImplicitCompanionObject().associateWith {
            ClassId(LuaStandardClassIds.BASE_LUA_INTERNAL_PACKAGE, Name.identifier("${it.identifier}CompanionObject")).classSymbol()
        }

    private fun primitivesWithImplicitCompanionObject(): List<Name> {
        val numbers =
            PrimitiveType.NUMBER_TYPES
                .filter { it.name != "LONG" && it.name != "CHAR" } // skip due to they have own explicit companions
                .map { it.typeName }

        return numbers + listOf(Name.identifier("String"), Name.identifier("Boolean"))
    }

    val luaEq: IrSimpleFunctionSymbol by LuaCallableIds.luaEq.functionSymbol()
    val luaNeq: IrSimpleFunctionSymbol by LuaCallableIds.luaNeq.functionSymbol()
    val luaGt: IrSimpleFunctionSymbol by LuaCallableIds.luaGt.functionSymbol()
    val luaGte: IrSimpleFunctionSymbol by LuaCallableIds.luaGte.functionSymbol()
    val luaLt: IrSimpleFunctionSymbol by LuaCallableIds.luaLt.functionSymbol()
    val luaLte: IrSimpleFunctionSymbol by LuaCallableIds.luaLte.functionSymbol()

    val luaNot: IrSimpleFunctionSymbol by LuaCallableIds.luaNot.functionSymbol()
    val luaAnd: IrSimpleFunctionSymbol by LuaCallableIds.luaAnd.functionSymbol()
    val luaOr: IrSimpleFunctionSymbol by LuaCallableIds.luaOr.functionSymbol()
    val luaUnaryMinus: IrSimpleFunctionSymbol by LuaCallableIds.luaUnaryMinus.functionSymbol()

    val luaPlus: IrSimpleFunctionSymbol by LuaCallableIds.luaPlus.functionSymbol()
    val luaMinus: IrSimpleFunctionSymbol by LuaCallableIds.luaMinus.functionSymbol()
    val luaMult: IrSimpleFunctionSymbol by LuaCallableIds.luaMult.functionSymbol()
    val luaDiv: IrSimpleFunctionSymbol by LuaCallableIds.luaDiv.functionSymbol()
    val luaMod: IrSimpleFunctionSymbol by LuaCallableIds.luaMod.functionSymbol()
    val luaPow: IrSimpleFunctionSymbol by LuaCallableIds.luaPow.functionSymbol()

    val luaConcat: IrSimpleFunctionSymbol by LuaCallableIds.luaConcat.functionSymbol()
    val luaLength: IrSimpleFunctionSymbol by LuaCallableIds.luaLength.functionSymbol()

    val luaEmptyTable: IrSimpleFunctionSymbol by LuaCallableIds.luaEmptyTable.functionSymbol()
    val luaTableGet: IrSimpleFunctionSymbol by LuaCallableIds.luaTableGet.functionSymbol()
    val luaTableSet: IrSimpleFunctionSymbol by LuaCallableIds.luaTableSet.functionSymbol()
    val unreachable: IrSimpleFunctionSymbol by LuaCallableIds.unreachable.functionSymbol()

    val luaEquals: IrSimpleFunctionSymbol by LuaCallableIds.equals.functionSymbol()
    val luaToString: IrSimpleFunctionSymbol by LuaCallableIds.toString.functionSymbol()
    val luaIntDiv: IrSimpleFunctionSymbol by LuaCallableIds.intDiv.functionSymbol()
    val luaRem: IrSimpleFunctionSymbol by LuaCallableIds.rem.functionSymbol()

    val ensureNotNull: IrSimpleFunctionSymbol by CallableIds.ensureNotNull.functionSymbol()

    val luaDefineClass: IrSimpleFunctionSymbol by LuaCallableIds.defineClass.functionSymbol()

    val luaAnyToString: IrSimpleFunctionSymbol by LuaCallableIds.anyToString.functionSymbol()
    val luaHashCode: IrSimpleFunctionSymbol by LuaCallableIds.hashCode.functionSymbol()
    val luaAnyHashCode: IrSimpleFunctionSymbol by LuaCallableIds.anyHashCode.functionSymbol()

    val luaTypeOf: IrSimpleFunctionSymbol by LuaCallableIds.luaTypeOf.functionSymbol()
    val luaIsTypeOf: IrSimpleFunctionSymbol by LuaCallableIds.isTypeOf.functionSymbol()
    val luaGetMetatable: IrSimpleFunctionSymbol by LuaCallableIds.luaGetMetatable.functionSymbol()
    val luaSetMetatable: IrSimpleFunctionSymbol by LuaCallableIds.luaSetMetatable.functionSymbol()
    val luaClass: IrSimpleFunctionSymbol by LuaCallableIds.luaClass.functionSymbol()

    val luaIsInstance: IrSimpleFunctionSymbol by LuaCallableIds.isInstance.functionSymbol()
    val luaIsInt: IrSimpleFunctionSymbol by LuaCallableIds.isInt.functionSymbol()
    val luaIsByte: IrSimpleFunctionSymbol by LuaCallableIds.isByte.functionSymbol()
    val luaIsShort: IrSimpleFunctionSymbol by LuaCallableIds.isShort.functionSymbol()

    val luaError: IrSimpleFunctionSymbol by LuaCallableIds.luaError.functionSymbol()
    val luaPCall: IrSimpleFunctionSymbol by LuaCallableIds.luaPCall.functionSymbol()
    val luaInternalError: IrClassSymbol by lazy {
        LuaClassIds.LuaInternalError.classSymbol()
    }

    val luaMultiReturn: IrSimpleFunctionSymbol by LuaCallableIds.luaMultiReturn.functionSymbol()
    val luaPackToTable: IrSimpleFunctionSymbol by LuaCallableIds.luaPackToTable.functionSymbol()

    val luaMainArgs: IrSimpleFunctionSymbol by LuaCallableIds.luaMainArgs.functionSymbol()
    val luaUnpack: IrSimpleFunctionSymbol by LuaCallableIds.luaUnpack.functionSymbol()

    val luaCompareTo: IrSimpleFunctionSymbol by LuaCallableIds.compareTo.functionSymbol()

    val luaStringGet: IrSimpleFunctionSymbol by LuaCallableIds.stringGet.functionSymbol()
    val luaStringSubSequence: IrSimpleFunctionSymbol by LuaCallableIds.stringSubSequence.functionSymbol()

    val luaNumberToInt: IrSimpleFunctionSymbol by LuaCallableIds.numberToInt.functionSymbol()
    val luaIntToByte: IrSimpleFunctionSymbol by LuaCallableIds.intToByte.functionSymbol()
    val luaIntToShort: IrSimpleFunctionSymbol by LuaCallableIds.intToShort.functionSymbol()
    val luaNumberToByte: IrSimpleFunctionSymbol by LuaCallableIds.numberToByte.functionSymbol()
    val luaNumberToShort: IrSimpleFunctionSymbol by LuaCallableIds.numberToShort.functionSymbol()

    val luaCharToInt: IrSimpleFunctionSymbol by LuaCallableIds.charToInt.functionSymbol()
    val luaCharToByte: IrSimpleFunctionSymbol by LuaCallableIds.charToByte.functionSymbol()
    val luaCharToShort: IrSimpleFunctionSymbol by LuaCallableIds.charToShort.functionSymbol()
    val luaIntToChar: IrSimpleFunctionSymbol by LuaCallableIds.intToChar.functionSymbol()
    val luaNumberToChar: IrSimpleFunctionSymbol by LuaCallableIds.numberToChar.functionSymbol()
    val luaCharPlusInt: IrSimpleFunctionSymbol by LuaCallableIds.charPlusInt.functionSymbol()
    val luaCharMinusChar: IrSimpleFunctionSymbol by LuaCallableIds.charMinusChar.functionSymbol()
    val luaCharMinusInt: IrSimpleFunctionSymbol by LuaCallableIds.charMinusInt.functionSymbol()
    val charSequenceClass: IrClassSymbol by lazy {
        LuaClassIds.CharSequence.classSymbol()
    }

    val luaCharSequenceLength: IrSimpleFunctionSymbol by LuaCallableIds.charSequenceLength.functionSymbol()
    val luaCharSequenceGet: IrSimpleFunctionSymbol by LuaCallableIds.charSequenceGet.functionSymbol()
    val luaCharSequenceSubSequence: IrSimpleFunctionSymbol by LuaCallableIds.charSequenceSubSequence.functionSymbol()

    val luaNumberRangeToNumber: IrSimpleFunctionSymbol by LuaCallableIds.numberRangeToNumber.functionSymbol()
    val luaCharRangeToChar: IrSimpleFunctionSymbol by LuaCallableIds.charRangeToChar.functionSymbol()

    val rangeUntilFunctions: Map<Pair<IrType, IrType>, IrSimpleFunctionSymbol> by CallableIds.until.functionSymbolAssociatedBy(
        condition = { it.hasShape(extensionReceiver = true, regularParameters = 1) },
        getKey = { it.parameters[0].type to it.parameters[1].type },
    )

    val luaBoolAnd: IrSimpleFunctionSymbol by LuaCallableIds.boolAnd.functionSymbol()
    val luaBoolOr: IrSimpleFunctionSymbol by LuaCallableIds.boolOr.functionSymbol()
    val luaBoolXor: IrSimpleFunctionSymbol by LuaCallableIds.boolXor.functionSymbol()

    val luaLongRangeToLong: IrSimpleFunctionSymbol by LuaCallableIds.longRangeToLong.functionSymbol()

    internal inner class LuaReflectionSymbols : ReflectionSymbols {
        override val createKType: IrSimpleFunctionSymbol by LuaReflectionCallableIds.createKType.functionSymbol()
        override val createDynamicKType: IrSimpleFunctionSymbol by LuaReflectionCallableIds.createDynamicKType.functionSymbol()
        override val createKTypeParameter: IrSimpleFunctionSymbol by LuaReflectionCallableIds.createKTypeParameter.functionSymbol()
        override val getStarKTypeProjection: IrSimpleFunctionSymbol by LuaReflectionCallableIds.getStarKTypeProjection.functionSymbol()
        override val createCovariantKTypeProjection: IrSimpleFunctionSymbol
            by LuaReflectionCallableIds.createCovariantKTypeProjection.functionSymbol()
        override val createInvariantKTypeProjection: IrSimpleFunctionSymbol
            by LuaReflectionCallableIds.createInvariantKTypeProjection.functionSymbol()
        override val createContravariantKTypeProjection: IrSimpleFunctionSymbol
            by LuaReflectionCallableIds.createContravariantKTypeProjection.functionSymbol()
        override val getKClass: IrSimpleFunctionSymbol by LuaReflectionCallableIds.getKClass.functionSymbol()
        override val getKClassFromExpression: IrSimpleFunctionSymbol by LuaReflectionCallableIds.getKClassFromExpression.functionSymbol()
        override val kTypeClass: IrClassSymbol = StandardClassIds.KType.classSymbol()
    }

    // runtime-specific bitwise symbols
    inner class LuaBitwiseSymbols internal constructor(
        callableIds: LuaBitwiseCallableIds,
    ) {
        val bitAnd: IrSimpleFunctionSymbol by callableIds.bitAnd.functionSymbol()
        val bitOr: IrSimpleFunctionSymbol by callableIds.bitOr.functionSymbol()
        val bitXor: IrSimpleFunctionSymbol by callableIds.bitXor.functionSymbol()
        val bitNot: IrSimpleFunctionSymbol by callableIds.bitNot.functionSymbol()
        val bitShl: IrSimpleFunctionSymbol by callableIds.bitShl.functionSymbol()
        val bitShr: IrSimpleFunctionSymbol by callableIds.bitShr.functionSymbol()
        val bitUshr: IrSimpleFunctionSymbol by callableIds.bitUshr.functionSymbol()
    }

    val bitwiseSymbols: Map<LuaBitwiseMode, LuaBitwiseSymbols> =
        LuaBitwiseMode.entries.associateWith { mode ->
            val callableIds =
                when (mode) {
                    LuaBitwiseMode.POLYFILL -> LuaBitwiseCallableIds.Polyfill
                    LuaBitwiseMode.BIT_LIB -> LuaBitwiseCallableIds.BitLib
                    LuaBitwiseMode.BIT32_LIB -> LuaBitwiseCallableIds.Bit32Lib
                    LuaBitwiseMode.NATIVE_64 -> LuaBitwiseCallableIds.Native64
                }
            LuaBitwiseSymbols(callableIds)
        }

    // Lua 5.4 bitwise intrinsics
    val luaBitwiseAnd: IrSimpleFunctionSymbol by LuaCallableIds.luaBitwiseAnd.functionSymbol()
    val luaBitwiseOr: IrSimpleFunctionSymbol by LuaCallableIds.luaBitwiseOr.functionSymbol()
    val luaBitwiseXor: IrSimpleFunctionSymbol by LuaCallableIds.luaBitwiseXor.functionSymbol()
    val luaBitwiseNot: IrSimpleFunctionSymbol by LuaCallableIds.luaBitwiseNot.functionSymbol()
    val luaShiftLeft: IrSimpleFunctionSymbol by LuaCallableIds.luaShiftLeft.functionSymbol()
    val luaShiftRight: IrSimpleFunctionSymbol by LuaCallableIds.luaShiftRight.functionSymbol()
    val luaFloorDiv: IrSimpleFunctionSymbol by LuaCallableIds.luaFloorDiv.functionSymbol()

    val isBoxedLong: IrSimpleFunctionSymbol by LuaCallableIds.isBoxedLong.functionSymbol()
    val isNativeLong: IrSimpleFunctionSymbol by LuaCallableIds.isNativeLong.functionSymbol()
    val int64ToString: IrSimpleFunctionSymbol by LuaCallableIds.int64ToString.functionSymbol()
    val int64Equals: IrSimpleFunctionSymbol by LuaCallableIds.int64Equals.functionSymbol()
    val int64HashCode: IrSimpleFunctionSymbol by LuaCallableIds.int64HashCode.functionSymbol()
    val int64Compare: IrSimpleFunctionSymbol by LuaCallableIds.int64Compare.functionSymbol()

    inner class LuaInt64Symbols internal constructor(
        callableIds: LuaInt64CallableIds,
    ) {
        val isLong: IrSimpleFunctionSymbol by callableIds.isLong.functionSymbol()
        val longFromInt: IrSimpleFunctionSymbol by callableIds.longFromInt.functionSymbol()
        val charToLong: IrSimpleFunctionSymbol by callableIds.charToLong.functionSymbol()
        val numberToLong: IrSimpleFunctionSymbol by callableIds.numberToLong.functionSymbol()
        val longToInt: IrSimpleFunctionSymbol by callableIds.longToInt.functionSymbol()
        val longToByte: IrSimpleFunctionSymbol by callableIds.longToByte.functionSymbol()
        val longToShort: IrSimpleFunctionSymbol by callableIds.longToShort.functionSymbol()
        val longToChar: IrSimpleFunctionSymbol by callableIds.longToChar.functionSymbol()
        val longToNumber: IrSimpleFunctionSymbol by callableIds.longToNumber.functionSymbol()

        val dynamicNumberToByte: IrSimpleFunctionSymbol by callableIds.dynamicNumberToByte.functionSymbol()
        val dynamicNumberToShort: IrSimpleFunctionSymbol by callableIds.dynamicNumberToShort.functionSymbol()
        val dynamicNumberToInt: IrSimpleFunctionSymbol by callableIds.dynamicNumberToInt.functionSymbol()
        val dynamicNumberToLong: IrSimpleFunctionSymbol by callableIds.dynamicNumberToLong.functionSymbol()
        val dynamicNumberToDouble: IrSimpleFunctionSymbol by callableIds.dynamicNumberToDouble.functionSymbol()
        val dynamicNumberToChar: IrSimpleFunctionSymbol by callableIds.dynamicNumberToChar.functionSymbol()

        val longEquals: IrSimpleFunctionSymbol by callableIds.longEquals.functionSymbol()
        val longCompare: IrSimpleFunctionSymbol by callableIds.longCompare.functionSymbol()
        val longHashCode: IrSimpleFunctionSymbol by callableIds.longHashCode.functionSymbol()
        val longLt: IrSimpleFunctionSymbol by callableIds.longLt.functionSymbol()
        val longLte: IrSimpleFunctionSymbol by callableIds.longLte.functionSymbol()
        val longGt: IrSimpleFunctionSymbol by callableIds.longGt.functionSymbol()
        val longGte: IrSimpleFunctionSymbol by callableIds.longGte.functionSymbol()

        val longNegate: IrSimpleFunctionSymbol by callableIds.longNegate.functionSymbol()
        val longInc: IrSimpleFunctionSymbol by callableIds.longInc.functionSymbol()
        val longDec: IrSimpleFunctionSymbol by callableIds.longDec.functionSymbol()
        val longAdd: IrSimpleFunctionSymbol by callableIds.longAdd.functionSymbol()
        val longSubtract: IrSimpleFunctionSymbol by callableIds.longSubtract.functionSymbol()
        val longMultiply: IrSimpleFunctionSymbol by callableIds.longMultiply.functionSymbol()
        val longDivide: IrSimpleFunctionSymbol by callableIds.longDivide.functionSymbol()
        val longModulo: IrSimpleFunctionSymbol by callableIds.longModulo.functionSymbol()
        val longAnd: IrSimpleFunctionSymbol by callableIds.longAnd.functionSymbol()
        val longOr: IrSimpleFunctionSymbol by callableIds.longOr.functionSymbol()
        val longXor: IrSimpleFunctionSymbol by callableIds.longXor.functionSymbol()
        val longInv: IrSimpleFunctionSymbol by callableIds.longInv.functionSymbol()
        val longShiftLeft: IrSimpleFunctionSymbol by callableIds.longShiftLeft.functionSymbol()
        val longShiftRight: IrSimpleFunctionSymbol by callableIds.longShiftRight.functionSymbol()
        val longShiftRightUnsigned: IrSimpleFunctionSymbol by callableIds.longShiftRightUnsigned.functionSymbol()
        val longToString: IrSimpleFunctionSymbol by callableIds.longToString.functionSymbol()
    }

    val int64Symbols: Map<LuaInteger64Mode, LuaInt64Symbols> =
        LuaInteger64Mode.entries.associateWith { mode ->
            val callableIds =
                when (mode) {
                    LuaInteger64Mode.EMULATED_DOUBLE -> LuaInt64CallableIds.Emulated
                    LuaInteger64Mode.NATIVE_INT64 -> LuaInt64CallableIds.Native
                }
            LuaInt64Symbols(callableIds)
        }

    val luaLongFromTwoInts: IrSimpleFunctionSymbol by LuaInt64CallableIds.Emulated.longFromTwoInts.functionSymbol()

    val reflectionSymbols: ReflectionSymbols = LuaReflectionSymbols()
    val primitiveClassesObject: IrClassSymbol = LuaClassIds.PrimitiveClasses.classSymbol()

    val getPropertyCallableRef: IrSimpleFunctionSymbol by LuaReflectionCallableIds.getPropertyCallableRef.functionSymbol()

    val luaGoto: IrSimpleFunctionSymbol by LuaCallableIds.luaGoto.functionSymbol()
    val luaLabel: IrSimpleFunctionSymbol by LuaCallableIds.luaLabel.functionSymbol()

    override val luaCode: IrSimpleFunctionSymbol by LuaStandardClassIds.Callables.LuaCode.functionSymbol()

    override fun isSideEffectFree(call: IrCall): Boolean =
        call.symbol == luaEmptyTable ||
                call.symbol == luaLongFromTwoInts ||
                int64Symbols.values.any { call.symbol == it.longFromInt } ||
                super.isSideEffectFree(call)
}

internal sealed class LuaBitwiseCallableIds(
    mode: LuaBitwiseMode,
) {
    private val subpackage =
        when (mode) {
            LuaBitwiseMode.POLYFILL -> "polyfill"
            LuaBitwiseMode.BIT_LIB -> "bitlib"
            LuaBitwiseMode.BIT32_LIB -> "bit32"
            LuaBitwiseMode.NATIVE_64 -> "native64"
        }
    private val modePackage =
        LuaStandardClassIds.BASE_LUA_INTERNAL_PACKAGE
            .child(Name.identifier("bitwise"))
            .child(Name.identifier(subpackage))

    protected val String.callableId get() = CallableId(modePackage, Name.identifier(this))

    val bitAnd = "bitAnd".callableId
    val bitOr = "bitOr".callableId
    val bitXor = "bitXor".callableId
    val bitNot = "bitNot".callableId
    val bitShl = "bitShl".callableId
    val bitShr = "bitShr".callableId
    val bitUshr = "bitUshr".callableId

    object Polyfill : LuaBitwiseCallableIds(LuaBitwiseMode.POLYFILL)

    object BitLib : LuaBitwiseCallableIds(LuaBitwiseMode.BIT_LIB)

    object Bit32Lib : LuaBitwiseCallableIds(LuaBitwiseMode.BIT32_LIB)

    object Native64 : LuaBitwiseCallableIds(LuaBitwiseMode.NATIVE_64)
}

internal sealed class LuaInt64CallableIds(
    mode: LuaInteger64Mode,
) {
    private val subpackage =
        when (mode) {
            LuaInteger64Mode.EMULATED_DOUBLE -> "emulated"
            LuaInteger64Mode.NATIVE_INT64 -> "native64"
        }
    private val modePackage =
        LuaStandardClassIds.BASE_LUA_INTERNAL_PACKAGE
            .child(Name.identifier("int64"))
            .child(Name.identifier(subpackage))

    protected val String.callableId get() = CallableId(modePackage, Name.identifier(this))

    val isLong = "isLong".callableId
    val longFromInt = "longFromInt".callableId
    val charToLong = "charToLong".callableId
    val numberToLong = "numberToLong".callableId
    val longToInt = "longToInt".callableId
    val longToByte = "longToByte".callableId
    val longToShort = "longToShort".callableId
    val longToChar = "longToChar".callableId
    val longToNumber = "longToNumber".callableId

    val dynamicNumberToByte = "dynamicNumberToByte".callableId
    val dynamicNumberToShort = "dynamicNumberToShort".callableId
    val dynamicNumberToInt = "dynamicNumberToInt".callableId
    val dynamicNumberToLong = "dynamicNumberToLong".callableId
    val dynamicNumberToDouble = "dynamicNumberToDouble".callableId
    val dynamicNumberToChar = "dynamicNumberToChar".callableId

    val longEquals = "longEquals".callableId
    val longCompare = "longCompare".callableId
    val longHashCode = "longHashCode".callableId
    val longLt = "longLt".callableId
    val longLte = "longLte".callableId
    val longGt = "longGt".callableId
    val longGte = "longGte".callableId

    val longNegate = "longNegate".callableId
    val longInc = "longInc".callableId
    val longDec = "longDec".callableId
    val longAdd = "longAdd".callableId
    val longSubtract = "longSubtract".callableId
    val longMultiply = "longMultiply".callableId
    val longDivide = "longDivide".callableId
    val longModulo = "longModulo".callableId
    val longAnd = "longAnd".callableId
    val longOr = "longOr".callableId
    val longXor = "longXor".callableId
    val longInv = "longInv".callableId
    val longShiftLeft = "longShiftLeft".callableId
    val longShiftRight = "longShiftRight".callableId
    val longShiftRightUnsigned = "longShiftRightUnsigned".callableId
    val longToString = "longToString".callableId

    object Native : LuaInt64CallableIds(LuaInteger64Mode.NATIVE_INT64)

    object Emulated : LuaInt64CallableIds(LuaInteger64Mode.EMULATED_DOUBLE) {
        val longFromTwoInts = "longFromTwoInts".callableId
    }
}

private object LuaClassIds {
    val StringBuilder = ClassId(StandardClassIds.BASE_TEXT_PACKAGE, Name.identifier("StringBuilder"))

    private val String.enumClassId get() = ClassId(StandardClassIds.BASE_ENUMS_PACKAGE, Name.identifier(this))
    private val String.luaInternalClassId get() = ClassId(LuaStandardClassIds.BASE_LUA_INTERNAL_PACKAGE, Name.identifier(this))
    private val String.luaClassId get() = ClassId(LuaStandardClassIds.BASE_LUA_PACKAGE, Name.identifier(this))

    val EnumEntries = "EnumEntries".enumClassId
    val FunctionAdapter = "FunctionAdapter".luaInternalClassId
    val DefaultConstructorMarker = "DefaultConstructorMarker".luaInternalClassId

    val LuaInternalError = "LuaInternalError".luaClassId

    val Continuation = ClassId(StandardClassIds.BASE_COROUTINES_PACKAGE, Name.identifier("Continuation"))
    val CharSequence = ClassId(StandardClassIds.BASE_KOTLIN_PACKAGE, Name.identifier("CharSequence"))
    val CoroutineImpl = ClassId(StandardClassIds.BASE_COROUTINES_PACKAGE, Name.identifier("CoroutineImpl"))
    val PrimitiveClasses = ClassId(LuaStandardClassIds.BASE_REFLECT_LUA_INTERNAL_PACKAGE, Name.identifier("PrimitiveClasses"))
}

private object LuaReflectionCallableIds {
    private val String.callableId get() = CallableId(LuaStandardClassIds.BASE_REFLECT_LUA_INTERNAL_PACKAGE, Name.identifier(this))

    val createKType = "createKType".callableId
    val createDynamicKType = "createDynamicKType".callableId
    val createKTypeParameter = "createKTypeParameter".callableId
    val getStarKTypeProjection = "getStarKTypeProjection".callableId
    val createCovariantKTypeProjection = "createCovariantKTypeProjection".callableId
    val createInvariantKTypeProjection = "createInvariantKTypeProjection".callableId
    val createContravariantKTypeProjection = "createContravariantKTypeProjection".callableId
    val getKClass = "getKClass".callableId
    val getKClassFromExpression = "getKClassFromExpression".callableId

    val getPropertyCallableRef = "getPropertyCallableRef".callableId
}

private object CallableIds {
    private val String.internalCallableId get() = CallableId(StandardClassIds.BASE_INTERNAL_PACKAGE, Name.identifier(this))
    private val String.kotlinCallableId get() = CallableId(StandardClassIds.BASE_KOTLIN_PACKAGE, Name.identifier(this))
    private val String.enumCallableId get() = CallableId(StandardClassIds.BASE_ENUMS_PACKAGE, Name.identifier(this))
    private val String.coroutinesIntrinsicsId get() = CallableId(StandardClassIds.BASE_COROUTINES_INTRINSICS_PACKAGE, Name.identifier(this))

    val ensureNotNull = "ensureNotNull".kotlinCallableId
    val throwNpe = "THROW_NPE".kotlinCallableId
    val throwCce = "THROW_CCE".kotlinCallableId
    val throwKotlinNothingValueException = "throwKotlinNothingValueException".kotlinCallableId
    val noWhenBranchMatchedException = "noWhenBranchMatchedException".kotlinCallableId
    val throwIse = "THROW_ISE".kotlinCallableId
    val throwIae = "THROW_IAE".kotlinCallableId

    val createEnumEntries = "createEnumEntries".enumCallableId
    val enumEntriesIntrinsic = "enumEntriesIntrinsic".enumCallableId

    val throwUninitializedPropertyAccessException = "throwUninitializedPropertyAccessException".internalCallableId
    val throwUnsupportedOperationException = "throwUnsupportedOperationException".kotlinCallableId

    val coroutineSuspended = "COROUTINE_SUSPENDED".coroutinesIntrinsicsId
    val suspendCoroutineUninterceptedOrReturn = "suspendCoroutineUninterceptedOrReturn".coroutinesIntrinsicsId
    val coroutineContext = "coroutineContext".coroutinesIntrinsicsId
    val coroutineGetContext = "coroutineGetContext".coroutinesIntrinsicsId

    val coroutineState = CallableId(Name.identifier("state")).withClassId(LuaClassIds.CoroutineImpl)
    val coroutineResult = CallableId(Name.identifier("result")).withClassId(LuaClassIds.CoroutineImpl)
    val coroutineException = CallableId(Name.identifier("exception")).withClassId(LuaClassIds.CoroutineImpl)
    val coroutineExceptionState = CallableId(Name.identifier("exceptionState")).withClassId(LuaClassIds.CoroutineImpl)
    val makeMainContinuation = CallableId(StandardClassIds.BASE_COROUTINES_PACKAGE, Name.identifier("makeMainContinuation"))

    val until = CallableId(StandardClassIds.BASE_RANGES_PACKAGE, Name.identifier("until"))
}

private object LuaCallableIds {
    private val String.luaCallableId get() = CallableId(LuaStandardClassIds.BASE_LUA_PACKAGE, Name.identifier(this))

    val luaEq = "luaEq".luaCallableId
    val luaNeq = "luaNeq".luaCallableId
    val luaGt = "luaGt".luaCallableId
    val luaGte = "luaGte".luaCallableId
    val luaLt = "luaLt".luaCallableId
    val luaLte = "luaLte".luaCallableId

    val luaNot = "luaNot".luaCallableId
    val luaAnd = "luaAnd".luaCallableId
    val luaOr = "luaOr".luaCallableId
    val luaUnaryMinus = "luaUnaryMinus".luaCallableId

    val luaPlus = "luaPlus".luaCallableId
    val luaMinus = "luaMinus".luaCallableId
    val luaMult = "luaMult".luaCallableId
    val luaDiv = "luaDiv".luaCallableId
    val luaMod = "luaMod".luaCallableId
    val luaPow = "luaPow".luaCallableId

    val luaConcat = "luaConcat".luaCallableId
    val luaLength = "luaLength".luaCallableId

    val luaEmptyTable = "luaEmptyTable".luaCallableId
    val luaTableGet = "luaTableGet".luaCallableId
    val luaTableSet = "luaTableSet".luaCallableId
    val unreachable = "unreachable".luaCallableId

    val equals = "equals".luaCallableId
    val intDiv = "intDiv".luaCallableId
    val rem = "rem".luaCallableId
    val toString = "toString".luaCallableId

    val defineClass = "defineClass".luaCallableId
    val anyToString = "anyToString".luaCallableId
    val hashCode = "hashCode".luaCallableId
    val anyHashCode = "anyHashCode".luaCallableId

    val luaTypeOf = "luaTypeOf".luaCallableId
    val isTypeOf = "isTypeOf".luaCallableId
    val luaGetMetatable = "luaGetMetatable".luaCallableId
    val luaSetMetatable = "luaSetMetatable".luaCallableId
    val luaClass = "luaClass".luaCallableId

    val isInstance = "isInstance".luaCallableId
    val isInt = "isInt".luaCallableId
    val isByte = "isByte".luaCallableId
    val isShort = "isShort".luaCallableId

    val luaError = "luaError".luaCallableId
    val luaPCall = "luaPCall".luaCallableId

    val luaMultiReturn = "luaMultiReturn".luaCallableId
    val luaPackToTable = "luaPackToTable".luaCallableId

    val luaMainArgs = "luaMainArgs".luaCallableId
    val luaUnpack = "luaUnpack".luaCallableId

    val compareTo = "compareTo".luaCallableId

    val stringGet = "stringGet".luaCallableId
    val stringSubSequence = "stringSubSequence".luaCallableId

    val numberToInt = "numberToInt".luaCallableId
    val intToByte = "intToByte".luaCallableId
    val intToShort = "intToShort".luaCallableId
    val numberToByte = "numberToByte".luaCallableId
    val numberToShort = "numberToShort".luaCallableId

    val charToInt = "charToInt".luaCallableId
    val charToByte = "charToByte".luaCallableId
    val charToShort = "charToShort".luaCallableId
    val intToChar = "intToChar".luaCallableId
    val numberToChar = "numberToChar".luaCallableId
    val charPlusInt = "charPlusInt".luaCallableId
    val charMinusChar = "charMinusChar".luaCallableId
    val charMinusInt = "charMinusInt".luaCallableId
    val charSequenceLength = "charSequenceLength".luaCallableId
    val charSequenceGet = "charSequenceGet".luaCallableId
    val charSequenceSubSequence = "charSequenceSubSequence".luaCallableId

    val numberRangeToNumber = "numberRangeToNumber".luaCallableId
    val charRangeToChar = "charRangeToChar".luaCallableId
    val boolAnd = "boolAnd".luaCallableId
    val boolOr = "boolOr".luaCallableId
    val boolXor = "boolXor".luaCallableId

    val longRangeToLong = "longRangeToLong".luaCallableId

    val luaBitwiseAnd = "luaBitwiseAnd".luaCallableId
    val luaBitwiseOr = "luaBitwiseOr".luaCallableId
    val luaBitwiseXor = "luaBitwiseXor".luaCallableId
    val luaBitwiseNot = "luaBitwiseNot".luaCallableId
    val luaShiftLeft = "luaShiftLeft".luaCallableId
    val luaShiftRight = "luaShiftRight".luaCallableId
    val luaFloorDiv = "luaFloorDiv".luaCallableId

    val getContinuation = "getContinuation".luaCallableId
    val returnIfSuspended = "returnIfSuspended".luaCallableId

    val isBoxedLong = "isBoxedLong".luaCallableId
    val isNativeLong = "isNativeLong".luaCallableId
    val int64ToString = "int64ToString".luaCallableId
    val int64Equals = "int64Equals".luaCallableId
    val int64HashCode = "int64HashCode".luaCallableId
    val int64Compare = "int64Compare".luaCallableId

    val luaGoto = "luaGoto".luaCallableId
    val luaLabel = "luaLabel".luaCallableId
}
