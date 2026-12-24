package it.unipr.cfg.expression.unary;

import it.unipr.cfg.type.primitive.RustBooleanType;
import it.unipr.frontend.RustFrontendUtilities;
import it.unipr.libraries.AutoDeref;
import it.unive.lisa.analysis.AbstractDomain;
import it.unive.lisa.analysis.AbstractLattice;
import it.unive.lisa.analysis.Analysis;
import it.unive.lisa.analysis.AnalysisState;
import it.unive.lisa.analysis.SemanticException;
import it.unive.lisa.analysis.StatementStore;
import it.unive.lisa.interprocedural.InterproceduralAnalysis;
import it.unive.lisa.program.cfg.CFG;
import it.unive.lisa.program.cfg.CodeLocation;
import it.unive.lisa.program.cfg.statement.Expression;
import it.unive.lisa.program.cfg.statement.Statement;
import it.unive.lisa.program.cfg.statement.UnaryExpression;
import it.unive.lisa.symbolic.SymbolicExpression;
import it.unive.lisa.symbolic.value.BinaryExpression;
import it.unive.lisa.symbolic.value.Constant;
import it.unive.lisa.symbolic.value.PushAny;
import it.unive.lisa.symbolic.value.operator.binary.NumericNonOverflowingSub;
import it.unive.lisa.symbolic.value.operator.unary.BitwiseNegation;
import it.unive.lisa.symbolic.value.operator.unary.LogicalNegation;
import it.unive.lisa.type.NumericType;
import it.unive.lisa.type.Type;
import it.unive.lisa.type.Untyped;
import java.math.BigInteger;

/**
 * Rust unary not expression (e.g., !x): the negation of a boolean, and the
 * bitwise complement of an integer (e.g., {@code !5} is {@code -6} for an
 * {@code i32}, and {@code 250} for a {@code u8}), also through references to
 * them (e.g., {@code !b}, with {@code b: &bool}, is {@code !*b}, see
 * {@link AutoDeref}), as Rust implements {@code Not} for the references to the
 * booleans and to the integers. The complement of an integer literal takes the
 * type inferred for it (e.g., {@code !x} is {@code 250} after
 * {@code let x: u8 = 5;}, see {@link it.unipr.cfg.RustTyper#typeLiterals}),
 * while the one of an integer whose type is not inferred (e.g., {@code !x}
 * after {@code let x = 5;}, as a later use might make it a {@code u8}) is an
 * unknown value, as it depends on the size and the signedness of its type, and
 * so is the result of any other type (e.g., a struct implementing {@code Not}),
 * as operator overloading is not modeled.
 * 
 * @author <a href="mailto:vincenzo.arceri@unipr.it">Vincenzo Arceri</a>
 * @author <a href="mailto:simone.gazza@studenti.unipr.it">Simone Gazza</a>
 */
public class RustNotExpression extends UnaryExpression {

	/**
	 * Builds the unary not expression.
	 * 
	 * @param cfg      the {@link CFG} where this expression lies
	 * @param location the location where this expression is defined
	 * @param expr     the inner
	 */
	public RustNotExpression(CFG cfg, CodeLocation location,
			Expression expr) {
		super(cfg, location, "!", resultType(expr), expr);
	}

	/**
	 * Yields the type of the result: the one of the boolean or of the integer
	 * that the operand is or refers to, {@link Untyped} otherwise.
	 */
	private static Type resultType(Expression expr) {
		Type type = AutoDeref.referencedType(expr.getStaticType());
		return type.isBooleanType() || (type.isNumericType() && type.asNumericType().isIntegral()) ? type
				: Untyped.INSTANCE;
	}

	@Override
	public <A extends AbstractLattice<A>, D extends AbstractDomain<A>> AnalysisState<A> fwdUnarySemantics(
			InterproceduralAnalysis<A, D> interprocedural,
			AnalysisState<A> state,
			SymbolicExpression expr,
			StatementStore<A> expressions)
			throws SemanticException {
		Analysis<A, D> analysis = interprocedural.getAnalysis();
		AnalysisState<A> values = AutoDeref.operandValues(analysis, state, expr, this);
		AnalysisState<A> result = state.bottomExecution();
		for (SymbolicExpression value : values.getExecutionExpressions())
			for (Type type : analysis.getRuntimeTypesOf(values, value, this))
				result = result.lub(analysis.smallStepSemantics(values, not(type, value), this));
		return result;
	}

	/**
	 * Yields the result of this operator on a value of the given type.
	 */
	private SymbolicExpression not(Type type, SymbolicExpression value) {
		if (type instanceof RustBooleanType)
			return new it.unive.lisa.symbolic.value.UnaryExpression(type, value, LogicalNegation.INSTANCE,
					getLocation());

		if (type.isNumericType() && type.asNumericType().isIntegral() && type.asNumericType().getNBits() > 0) {
			NumericType integer = type.asNumericType();
			if (!integer.isUnsigned())
				// two's complement: !x is -x - 1
				return new it.unive.lisa.symbolic.value.UnaryExpression(type, value, BitwiseNegation.INSTANCE,
						getLocation());
			// !x is MAX - x
			BigInteger max = BigInteger.ONE.shiftLeft(integer.getNBits()).subtract(BigInteger.ONE);
			Constant constant = new Constant(type, RustFrontendUtilities.integerValue(max.toString()), getLocation());
			return new BinaryExpression(type, constant, value, NumericNonOverflowingSub.INSTANCE, getLocation());
		}

		// an integer whose size is not known, or a value of another type: an
		// unknown value
		return new PushAny(getStaticType(), getLocation());
	}

	@Override
	protected int compareSameClassAndParams(Statement o) {
		return 0; // no extra fields to compare
	}
}
