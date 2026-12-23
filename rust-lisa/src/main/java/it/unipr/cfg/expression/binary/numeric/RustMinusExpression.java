package it.unipr.cfg.expression.binary.numeric;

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
import it.unive.lisa.symbolic.value.PushAny;
import it.unive.lisa.symbolic.value.operator.unary.NumericNegation;
import it.unive.lisa.type.Type;

/**
 * Rust unary minus expression (e.g., -x). The opposite of a number has its type
 * (e.g., {@code -x} is an {@code i64} when {@code x} is, and {@code -8} an
 * integer literal whose type is not inferred, as {@code 8}), and so has the
 * opposite of a reference to a number (e.g., {@code -r}, with {@code r: &i32},
 * is an {@code i32}), that is the opposite of the number it refers to, as
 * {@code -*r} (see {@link AutoDeref}). The opposite of a value of any other
 * type (e.g., a struct implementing {@code Neg}) is an unknown value, as
 * operator overloading is not modeled. As for the other integer operations, the
 * overflows (e.g., {@code -i32::MIN}) are not modeled: the integers are
 * unbounded.
 * 
 * @author <a href="mailto:vincenzo.arceri@unipr.it">Vincenzo Arceri</a>
 * @author <a href="mailto:simone.gazza@studenti.unipr.it">Simone Gazza</a>
 */
public class RustMinusExpression extends UnaryExpression {

	/**
	 * Builds the unary minus expression.
	 * 
	 * @param cfg      the {@link CFG} where this expression lies
	 * @param location the location where this expression is defined
	 * @param expr     the inner
	 */
	public RustMinusExpression(CFG cfg, CodeLocation location,
			Expression expr) {
		super(cfg, location, "-", AutoDeref.numericType(expr.getStaticType()), expr);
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
				if (type.isNumericType())
					// the opposite has the type of the number, as the result
					// of the binary operations
					result = result.lub(analysis.smallStepSemantics(values,
							new it.unive.lisa.symbolic.value.UnaryExpression(type, value, NumericNegation.INSTANCE,
									getLocation()),
							this));
				else
					// not a number: an unknown value
					result = result.lub(analysis.smallStepSemantics(values,
							new PushAny(getStaticType(), getLocation()), this));
		return result;
	}

	@Override
	protected int compareSameClassAndParams(Statement o) {
		return 0; // no extra fields to compare
	}
}
