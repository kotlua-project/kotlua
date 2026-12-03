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
package io.github.kotlua.parser

import io.github.kotlua.ast.*
import io.github.kotlua.parser.generated.LuaParser

internal class LuaAstMapperVisitor(
    private val scopeContext: LuaScopeContext,
) : AntlrLuaBaseVisitor<LuaNode?>() {
    override fun visitChunk(ctx: LuaParser.ChunkContext): LuaBlock =
        scopeContext.withBlock("<chunk>") { scope ->
            LuaBlock(
                statements = mapChunkStatements(ctx),
                scope = scope,
            )
        }

    override fun visitBlock(ctx: LuaParser.BlockContext): LuaBlock =
        scopeContext.withBlock { scope ->
            LuaBlock(
                statements = mapChunkStatements(ctx.chunk()),
                scope = scope,
            )
        }

    private fun mapChunkStatements(ctx: LuaParser.ChunkContext): List<LuaStatement> =
        buildList {
            ctx.stat().forEach { statCtx ->
                add(visitNode<LuaStatement>(statCtx))
            }
            ctx.retstat()?.let { retStatCtx ->
                add(visitNode<LuaStatement>(retStatCtx))
            }
        }

    override fun visitEmptyStat(ctx: LuaParser.EmptyStatContext): LuaStatement = LuaStatement.Empty

    override fun visitAssignStat(ctx: LuaParser.AssignStatContext): LuaStatement =
        LuaStatement.Assignment(
            targets = visitAll<LuaLValue>(ctx.varlist().var_()),
            values = visitAll<LuaExpression>(ctx.explist().exp()),
        )

    override fun visitFunctionCallStat(ctx: LuaParser.FunctionCallStatContext): LuaStatement = visitNode<LuaStatement>(ctx.functioncall())

    override fun visitLabelStat(ctx: LuaParser.LabelStatContext): LuaStatement =
        LuaStatement.Label(
            name = scopeContext.declareLabel(ctx.label().name().text),
        )

    override fun visitGotoStat(ctx: LuaParser.GotoStatContext): LuaStatement =
        LuaStatement.Goto(
            target = scopeContext.resolveLabel(ctx.name().text),
        )

    override fun visitDoStat(ctx: LuaParser.DoStatContext): LuaStatement = visitBlock(ctx.block())

    override fun visitWhileStat(ctx: LuaParser.WhileStatContext): LuaStatement {
        val condition = visitNode<LuaExpression>(ctx.exp())
        val body = visitBlock(ctx.block())
        return LuaStatement.While(condition = condition, body = body)
    }

    override fun visitRepeatStat(ctx: LuaParser.RepeatStatContext): LuaStatement =
        scopeContext.withBlock("<repeat>") { scope ->
            val body =
                LuaBlock(
                    statements = mapChunkStatements(ctx.block().chunk()),
                    scope = scope,
                )
            val condition = visitNode<LuaExpression>(ctx.exp())
            LuaStatement.RepeatUntil(body = body, condition = condition)
        }

    override fun visitContinueStat(ctx: LuaParser.ContinueStatContext): LuaStatement = LuaStatement.Continue

    override fun visitIfStat(ctx: LuaParser.IfStatContext): LuaStatement {
        val condition = visitNode<LuaExpression>(ctx.cond!!)
        val thenBlock = visitBlock(ctx.thenBlock!!)
        val elseIfs =
            ctx.elseifCond.zip(ctx.elseifBlock) { condCtx, blockCtx ->
                LuaStatement.If.ElseIf(
                    condition = visitNode<LuaExpression>(condCtx),
                    block = visitBlock(blockCtx),
                )
            }
        val elseBlock = ctx.elseBlock?.let { visitBlock(it) }

        return LuaStatement.If(
            condition = condition,
            thenBlock = thenBlock,
            elseIfs = elseIfs,
            elseBlock = elseBlock,
        )
    }

    override fun visitNumericForStat(ctx: LuaParser.NumericForStatContext): LuaStatement {
        val start = visitNode<LuaExpression>(ctx.exp(0)!!)
        val limit = visitNode<LuaExpression>(ctx.exp(1)!!)
        val step = ctx.exp(2)?.let { visitNode<LuaExpression>(it) }

        return scopeContext.withBlock("<numeric for>") { scope ->
            val variable = scopeContext.declareLocal(ctx.name().text)
            val body =
                LuaBlock(
                    statements = mapChunkStatements(ctx.block().chunk()),
                    scope = scope,
                )
            LuaStatement.NumericFor(
                variable = variable,
                start = start,
                limit = limit,
                step = step,
                body = body,
            )
        }
    }

    override fun visitGenericForStat(ctx: LuaParser.GenericForStatContext): LuaStatement {
        val iterators = visitAll<LuaExpression>(ctx.explist().exp())

        return scopeContext.withBlock("<generic for>") { scope ->
            val variables = ctx.namelist().name().map { scopeContext.declareLocal(it.text) }
            val body =
                LuaBlock(
                    statements = mapChunkStatements(ctx.block().chunk()),
                    scope = scope,
                )
            LuaStatement.GenericFor(
                variables = variables,
                iterators = iterators,
                body = body,
            )
        }
    }

    override fun visitFunctionDeclStat(ctx: LuaParser.FunctionDeclStatContext): LuaStatement {
        val funcNameCtx = ctx.funcname()
        val allNames = funcNameCtx.name().map { it.text }
        val hasMethod = funcNameCtx.text.contains(':')

        val receiverChain = if (hasMethod) allNames.dropLast(1) else allNames
        val methodName = if (hasMethod) allNames.last() else null

        var target: LuaLValue = scopeContext.resolveName(receiverChain.first())
        for (field in receiverChain.drop(1)) {
            target = LuaLValue.TableField(target = target, fieldName = field)
        }

        val fn = mapFuncbody(ctx.funcbody(), hasImplicitSelf = hasMethod)
        return LuaStatement.FunctionDeclaration(
            target = target,
            methodName = methodName,
            function = fn,
        )
    }

    override fun visitLocalFunctionDeclStat(ctx: LuaParser.LocalFunctionDeclStatContext): LuaStatement {
        val name = scopeContext.declareLocal(ctx.name().text)
        val fn = mapFuncbody(ctx.funcbody(), hasImplicitSelf = false)
        return LuaStatement.LocalFunctionDeclaration(name = name, function = fn)
    }

    override fun visitGlobalFunctionDeclStat(ctx: LuaParser.GlobalFunctionDeclStatContext): LuaStatement {
        val name = scopeContext.resolveName(ctx.name().text)
        val fn = mapFuncbody(ctx.funcbody(), hasImplicitSelf = false)
        return LuaStatement.GlobalFunctionDeclaration(name = name, function = fn)
    }

    override fun visitLocalVarDeclStat(ctx: LuaParser.LocalVarDeclStatContext): LuaStatement {
        val initializers =
            ctx
                .explist()
                ?.exp()
                ?.let { visitAll<LuaExpression>(it) }
                .orEmpty()
        val parsed = parseAttNameList(ctx.attnamelist())
        val names = parsed.names.map { scopeContext.declareLocal(it) }
        return LuaStatement.LocalVarDeclaration(
            names = names,
            initializers = initializers,
            attributes = parsed.attributes,
            defaultAttribute = parsed.defaultAttribute,
        )
    }

    override fun visitGlobalVarDeclStat(ctx: LuaParser.GlobalVarDeclStatContext): LuaStatement {
        val initializers =
            ctx
                .explist()
                ?.exp()
                ?.let { visitAll<LuaExpression>(it) }
                .orEmpty()
        val parsed = parseAttNameList(ctx.attnamelist())
        val names = parsed.names.map { scopeContext.resolveName(it) }
        return LuaStatement.GlobalVarDeclaration(
            names = names,
            initializers = initializers,
            attributes = parsed.attributes,
            defaultAttribute = parsed.defaultAttribute,
        )
    }

    override fun visitGlobalWildcardStat(ctx: LuaParser.GlobalWildcardStatContext): LuaStatement =
        LuaStatement.GlobalWildcard(
            attribute = ctx.attrib()?.let(::parseVarAttribute),
        )

    private data class ParsedAttNameList(
        val names: List<String>,
        val attributes: List<LuaVarAttribute?>,
        val defaultAttribute: LuaVarAttribute?,
    )

    private fun parseAttNameList(ctx: LuaParser.AttnamelistContext): ParsedAttNameList {
        val names = mutableListOf<String>()
        val attributes = mutableListOf<LuaVarAttribute?>()
        var defaultAttribute: LuaVarAttribute? = null

        for (child in ctx.children.orEmpty()) {
            when (child) {
                is LuaParser.AttribContext -> {
                    val attr = parseVarAttribute(child)
                    if (names.isEmpty()) {
                        defaultAttribute = attr
                    } else {
                        attributes[attributes.lastIndex] = attr
                    }
                }

                is LuaParser.NameContext -> {
                    names += child.text
                    attributes += null
                }
            }
        }

        val normalizedAttributes = if (attributes.any { it != null }) attributes else emptyList()
        return ParsedAttNameList(
            names = names,
            attributes = normalizedAttributes,
            defaultAttribute = defaultAttribute,
        )
    }

    private fun parseVarAttribute(ctx: LuaParser.AttribContext): LuaVarAttribute {
        val keyword = ctx.name().text
        return LuaVarAttribute.fromKeywordOrNull(keyword)
            ?: error("Unknown Lua variable attribute: <$keyword>")
    }

    override fun visitReturnStat(ctx: LuaParser.ReturnStatContext): LuaStatement {
        val values =
            ctx
                .explist()
                ?.exp()
                ?.let { visitAll<LuaExpression>(it) }
                .orEmpty()
        return LuaStatement.Return(values = values)
    }

    override fun visitBreakStat(ctx: LuaParser.BreakStatContext): LuaStatement = LuaStatement.Break

    override fun visitNameVar(ctx: LuaParser.NameVarContext): LuaLValue = scopeContext.resolveName(ctx.name().text)

    override fun visitIndexVar(ctx: LuaParser.IndexVarContext): LuaLValue =
        LuaLValue.TableIndex(
            target = visitNode<LuaExpression>(ctx.prefixexp()),
            index = visitNode<LuaExpression>(ctx.exp()),
        )

    override fun visitFieldVar(ctx: LuaParser.FieldVarContext): LuaLValue =
        LuaLValue.TableField(
            target = visitNode<LuaExpression>(ctx.prefixexp()),
            fieldName = ctx.name().text,
        )

    override fun visitNilExpr(ctx: LuaParser.NilExprContext): LuaExpression = LuaExpression.NilLiteral

    override fun visitFalseExpr(ctx: LuaParser.FalseExprContext): LuaExpression = LuaExpression.BooleanLiteral(false)

    override fun visitTrueExpr(ctx: LuaParser.TrueExprContext): LuaExpression = LuaExpression.BooleanLiteral(true)

    override fun visitVarargExpr(ctx: LuaParser.VarargExprContext): LuaExpression = LuaExpression.VarargLiteral

    override fun visitNumberExpr(ctx: LuaParser.NumberExprContext): LuaExpression = parseLuaNumber(ctx.NUMBER().text)

    override fun visitStringExpr(ctx: LuaParser.StringExprContext): LuaExpression =
        LuaExpression.StringLiteral(parseLuaString(ctx.STRING().text))

    override fun visitFunctionExpr(ctx: LuaParser.FunctionExprContext): LuaExpression =
        visitNode<LuaExpression.AnonymousFunction>(ctx.function())

    override fun visitFunction(ctx: LuaParser.FunctionContext): LuaExpression.AnonymousFunction =
        mapFuncbody(ctx.funcbody(), hasImplicitSelf = false)

    override fun visitFuncbody(ctx: LuaParser.FuncbodyContext): LuaExpression.AnonymousFunction = mapFuncbody(ctx, hasImplicitSelf = false)

    private fun mapFuncbody(
        ctx: LuaParser.FuncbodyContext,
        hasImplicitSelf: Boolean,
    ): LuaExpression.AnonymousFunction =
        scopeContext.withFunction { fnScope ->
            if (hasImplicitSelf) {
                scopeContext.declareLocal("self")
            }

            val (parameters, isVararg, varargName) =
                when (val parlist = ctx.parlist()) {
                    is LuaParser.NamedParListContext -> {
                        val params = parlist.namelist().name().map { scopeContext.declareLocal(it.text) }
                        val vararg = parlist.varargparam()
                        val vName = vararg?.name()?.let { scopeContext.declareLocal(it.text) }
                        Triple(params, vararg != null, vName)
                    }

                    is LuaParser.VarargParListContext -> {
                        val vararg = parlist.varargparam()
                        val vName = vararg.name()?.let { scopeContext.declareLocal(it.text) }
                        Triple(emptyList(), true, vName)
                    }

                    null -> {
                        Triple(emptyList(), false, null)
                    }

                    else -> {
                        Triple(emptyList(), false, null)
                    }
                }

            val body = visitBlock(ctx.block())
            LuaExpression.AnonymousFunction(
                parameters = parameters,
                isVararg = isVararg,
                block = body,
                scope = fnScope,
                varargName = varargName,
            )
        }

    override fun visitTableConstructorExpr(ctx: LuaParser.TableConstructorExprContext): LuaExpression =
        visitTableconstructor(ctx.tableconstructor())

    override fun visitTableconstructor(ctx: LuaParser.TableconstructorContext): LuaExpression.TableConstructor {
        val fields =
            ctx
                .fieldlist()
                ?.field()
                ?.let { visitAll<LuaField>(it) }
                .orEmpty()
        return LuaExpression.TableConstructor(fields = fields)
    }

    override fun visitIndexedField(ctx: LuaParser.IndexedFieldContext): LuaField =
        LuaField.Indexed(key = visitNode(ctx.exp(0)!!), value = visitNode(ctx.exp(1)!!))

    override fun visitNamedField(ctx: LuaParser.NamedFieldContext): LuaField =
        LuaField.Named(name = ctx.name().text, value = visitNode(ctx.exp()))

    override fun visitPositionalField(ctx: LuaParser.PositionalFieldContext): LuaField = LuaField.Positional(value = visitNode(ctx.exp()))

    override fun visitUnaryExpr(ctx: LuaParser.UnaryExprContext): LuaExpression {
        val op =
            when (val text = ctx.op?.text) {
                "not" -> LuaUnaryOperator.Not
                "#" -> LuaUnaryOperator.Length
                "-" -> LuaUnaryOperator.Negate
                "~" -> LuaUnaryOperator.BitNot
                else -> error("Unknown unary operator: $text")
            }
        return LuaExpression.UnaryOp(op = op, operand = visitNode(ctx.exp()))
    }

    override fun visitPowExpr(ctx: LuaParser.PowExprContext): LuaExpression = binary(ctx.exp(0)!!, LuaBinaryOperator.Power, ctx.exp(1)!!)

    override fun visitMulDivModExpr(ctx: LuaParser.MulDivModExprContext): LuaExpression {
        val op =
            when (val text = ctx.op?.text) {
                "*" -> LuaBinaryOperator.Multiply
                "/" -> LuaBinaryOperator.Divide
                "//" -> LuaBinaryOperator.FloorDivide
                "%" -> LuaBinaryOperator.Modulo
                else -> error("Unknown multiplicative operator: $text")
            }
        return binary(ctx.exp(0)!!, op, ctx.exp(1)!!)
    }

    override fun visitAddSubExpr(ctx: LuaParser.AddSubExprContext): LuaExpression {
        val op =
            when (val text = ctx.op?.text) {
                "+" -> LuaBinaryOperator.Add
                "-" -> LuaBinaryOperator.Subtract
                else -> error("Unknown additive operator: $text")
            }
        return binary(ctx.exp(0)!!, op, ctx.exp(1)!!)
    }

    override fun visitConcatExpr(ctx: LuaParser.ConcatExprContext): LuaExpression =
        binary(ctx.exp(0)!!, LuaBinaryOperator.Concat, ctx.exp(1)!!)

    override fun visitShiftExpr(ctx: LuaParser.ShiftExprContext): LuaExpression {
        val op =
            when (val text = ctx.op?.text) {
                "<<" -> LuaBinaryOperator.ShiftLeft
                ">>" -> LuaBinaryOperator.ShiftRight
                else -> error("Unknown shift operator: $text")
            }
        return binary(ctx.exp(0)!!, op, ctx.exp(1)!!)
    }

    override fun visitBitAndExpr(ctx: LuaParser.BitAndExprContext): LuaExpression =
        binary(ctx.exp(0)!!, LuaBinaryOperator.BitAnd, ctx.exp(1)!!)

    override fun visitBitXorExpr(ctx: LuaParser.BitXorExprContext): LuaExpression =
        binary(ctx.exp(0)!!, LuaBinaryOperator.BitXor, ctx.exp(1)!!)

    override fun visitBitOrExpr(ctx: LuaParser.BitOrExprContext): LuaExpression =
        binary(ctx.exp(0)!!, LuaBinaryOperator.BitOr, ctx.exp(1)!!)

    override fun visitRelExpr(ctx: LuaParser.RelExprContext): LuaExpression {
        val op =
            when (val text = ctx.op?.text) {
                "<" -> LuaBinaryOperator.Lt
                ">" -> LuaBinaryOperator.Gt
                "<=" -> LuaBinaryOperator.Lte
                ">=" -> LuaBinaryOperator.Gte
                "~=" -> LuaBinaryOperator.Neq
                "==" -> LuaBinaryOperator.Eq
                else -> error("Unknown relational operator: $text")
            }
        return binary(ctx.exp(0)!!, op, ctx.exp(1)!!)
    }

    override fun visitAndExpr(ctx: LuaParser.AndExprContext): LuaExpression = binary(ctx.exp(0)!!, LuaBinaryOperator.And, ctx.exp(1)!!)

    override fun visitOrExpr(ctx: LuaParser.OrExprContext): LuaExpression = binary(ctx.exp(0)!!, LuaBinaryOperator.Or, ctx.exp(1)!!)

    private fun binary(
        left: LuaParser.ExpContext,
        op: LuaBinaryOperator,
        right: LuaParser.ExpContext,
    ): LuaExpression.BinaryOp =
        LuaExpression.BinaryOp(
            left = visitNode(left),
            op = op,
            right = visitNode(right),
        )

    override fun visitPrefixExpr(ctx: LuaParser.PrefixExprContext): LuaExpression = visitNode(ctx.prefixexp())

    override fun visitNamePrefixExp(ctx: LuaParser.NamePrefixExpContext): LuaExpression = scopeContext.resolveName(ctx.name().text)

    override fun visitParenPrefixExp(ctx: LuaParser.ParenPrefixExpContext): LuaExpression = visitNode(ctx.exp())

    override fun visitIndexPrefixExp(ctx: LuaParser.IndexPrefixExpContext): LuaExpression =
        LuaLValue.TableIndex(
            target = visitNode(ctx.prefixexp()),
            index = visitNode(ctx.exp()),
        )

    override fun visitFieldPrefixExp(ctx: LuaParser.FieldPrefixExpContext): LuaExpression =
        LuaLValue.TableField(
            target = visitNode(ctx.prefixexp()),
            fieldName = ctx.name().text,
        )

    override fun visitCallPrefixExp(ctx: LuaParser.CallPrefixExpContext): LuaExpression =
        LuaExpression.FunctionCall(
            target = visitNode(ctx.prefixexp()),
            args = extractArgs(ctx.args()),
        )

    override fun visitMethodCallPrefixExp(ctx: LuaParser.MethodCallPrefixExpContext): LuaExpression =
        LuaExpression.MethodCall(
            target = visitNode(ctx.prefixexp()),
            methodName = ctx.name().text,
            args = extractArgs(ctx.args()),
        )

    override fun visitCallFunctionCall(ctx: LuaParser.CallFunctionCallContext): LuaExpression =
        LuaExpression.FunctionCall(
            target = visitNode(ctx.prefixexp()),
            args = extractArgs(ctx.args()),
        )

    override fun visitMethodCallFunctionCall(ctx: LuaParser.MethodCallFunctionCallContext): LuaExpression =
        LuaExpression.MethodCall(
            target = visitNode(ctx.prefixexp()),
            methodName = ctx.name().text,
            args = extractArgs(ctx.args()),
        )

    private fun extractArgs(ctx: LuaParser.ArgsContext): List<LuaExpression> =
        when (ctx) {
            is LuaParser.ParenArgsContext -> {
                ctx
                    .explist()
                    ?.exp()
                    ?.let { visitAll<LuaExpression>(it) }
                    .orEmpty()
            }

            is LuaParser.TableArgsContext -> {
                listOf(visitTableconstructor(ctx.tableconstructor()))
            }

            is LuaParser.StringArgsContext -> {
                listOf(LuaExpression.StringLiteral(parseLuaString(ctx.STRING().text)))
            }

            else -> {
                error("Unsupported args context: $ctx")
            }
        }

    private fun parseLuaNumber(text: String): LuaExpression {
        if (text.startsWith("0x", ignoreCase = true)) {
            val hex = text.substring(2)
            if ('.' in hex || 'p' in hex || 'P' in hex) {
                val normalized = if ('p' in text || 'P' in text) text else "${text}p0"
                return LuaExpression.DoubleLiteral(normalized.toDouble())
            }
            hex.toIntOrNull(16)?.let { return LuaExpression.IntLiteral(it) }
            hex.toLongOrNull(16)?.let { return LuaExpression.LongLiteral(it) }
            val asDouble = hex.fold(0.0) { acc, c -> acc * 16.0 + c.digitToInt(16) }
            return LuaExpression.DoubleLiteral(asDouble)
        }
        if ('.' !in text && 'e' !in text && 'E' !in text) {
            text.toIntOrNull()?.let { return LuaExpression.IntLiteral(it) }
            text.toLongOrNull()?.let { return LuaExpression.LongLiteral(it) }
        }
        return LuaExpression.DoubleLiteral(text.toDouble())
    }

    private fun parseLuaString(raw: String): String {
        if (raw.startsWith("[")) {
            val openBracketEnd = raw.indexOf('[', startIndex = 1)
            val eqCount = openBracketEnd - 1
            val content = raw.substring(openBracketEnd + 1, raw.length - (eqCount + 2))
            return when {
                content.startsWith("\r\n") || content.startsWith("\n\r") -> content.substring(2)
                content.startsWith("\n") || content.startsWith("\r") -> content.substring(1)
                else -> content
            }
        }

        val inner = raw.substring(1, raw.length - 1)
        val result = StringBuilder(inner.length)
        var i = 0
        while (i < inner.length) {
            val ch = inner[i]
            if (ch != '\\') {
                result.append(ch)
                i++
                continue
            }
            i++
            if (i >= inner.length) break
            when (val esc = inner[i]) {
                'a' -> {
                    result.append('\u0007')
                    i++
                }

                'b' -> {
                    result.append('\b')
                    i++
                }

                'f' -> {
                    result.append('\u000C')
                    i++
                }

                'n' -> {
                    result.append('\n')
                    i++
                }

                'r' -> {
                    result.append('\r')
                    i++
                }

                't' -> {
                    result.append('\t')
                    i++
                }

                'v' -> {
                    result.append('\u000B')
                    i++
                }

                'z' -> {
                    i++
                    while (i < inner.length && inner[i] in " \t\r\n\u000B\u000C") {
                        i++
                    }
                }

                'x' -> {
                    require(i + 2 < inner.length) { "Incomplete hex escape sequence" }
                    val code = inner.substring(i + 1, i + 3).toInt(16)
                    result.append(Char(code))
                    i += 3
                }

                'u' -> {
                    require(i + 1 < inner.length && inner[i + 1] == '{') { "Invalid unicode escape sequence" }
                    val closeBrace = inner.indexOf('}', startIndex = i + 2)
                    require(closeBrace != -1) { "Unterminated unicode escape sequence" }
                    val code = inner.substring(i + 2, closeBrace).toInt(16)
                    require(code <= 0x10FFFF) { "Unicode escape sequence out of range: \\u{${inner.substring(i + 2, closeBrace)}}" }
                    if (code <= 0xFFFF) {
                        result.append(Char(code))
                    } else {
                        val high = ((code - 0x10000) ushr 10) + 0xD800
                        val low = ((code - 0x10000) and 0x3FF) + 0xDC00
                        result.append(Char(high)).append(Char(low))
                    }
                    i = closeBrace + 1
                }

                '\\', '"', '\'' -> {
                    result.append(esc)
                    i++
                }

                '\r' -> {
                    result.append('\n')
                    i += if (i + 1 < inner.length && inner[i + 1] == '\n') 2 else 1
                }

                '\n' -> {
                    result.append('\n')
                    i += if (i + 1 < inner.length && inner[i + 1] == '\r') 2 else 1
                }

                in '0'..'9' -> {
                    var code = 0
                    var digits = 0
                    while (digits < 3 && i < inner.length && inner[i] in '0'..'9') {
                        code = code * 10 + (inner[i] - '0')
                        i++
                        digits++
                    }
                    require(code <= 255) { "Decimal escape sequence out of range: \\$code" }
                    result.append(Char(code))
                }

                else -> {
                    error("Invalid escape sequence: \\$esc")
                }
            }
        }
        return result.toString()
    }
}
