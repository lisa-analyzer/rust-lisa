package it.unipr.cfg.expression.unary;

import it.unipr.cfg.pattern.RustPattern;
import it.unipr.cfg.type.primitive.RustBooleanType;
import it.unive.lisa.analysis.AbstractDomain;
import it.unive.lisa.analysis.AbstractLattice;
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
import java.util.Objects;

/**
 * The destructuring of a value through a pattern, as in the arms of a
 * {@code match}, in {@code if let}/{@code while let} and in {@code let}: the
 * value is matched against the pattern, binding the variables of the pattern to
 * the corresponding parts of the value. This expression yields whether the
 * value matches the pattern.
 * 
 * @author <a href="mailto:vincenzo.arceri@unipr.it">Vincenzo Arceri</a>
 * @author <a href="mailto:simone.gazza@studenti.unipr.it">Simone Gazza</a>
 */
public class RustDestructuringExpression extends UnaryExpression {

	private final RustPattern pattern;

	/**
	 * Builds the destructuring expression.
	 * 
	 * @param cfg      the {@link CFG} where this expression lies
	 * @param location the location where this expression is defined
	 * @param value    the value to destructure
	 * @param pattern  the pattern
	 */
	public RustDestructuringExpression(CFG cfg, CodeLocation location, Expression value, RustPattern pattern) {
		super(cfg, location, "let", RustBooleanType.getInstance(), value);
		this.pattern = pattern;
	}

	/**
	 * Yields the pattern of this expression.
	 * 
	 * @return the pattern
	 */
	public RustPattern getPattern() {
		return pattern;
	}

	@Override
	public String toString() {
		return "let " + pattern + " = " + getSubExpression();
	}

	@Override
	public <A extends AbstractLattice<A>, D extends AbstractDomain<A>> AnalysisState<A> fwdUnarySemantics(
			InterproceduralAnalysis<A, D> interprocedural,
			AnalysisState<A> state,
			SymbolicExpression expr,
			StatementStore<A> expressions)
			throws SemanticException {
		return pattern.match(state, expr, interprocedural.getAnalysis(), this);
	}

	@Override
	protected int compareSameClassAndParams(Statement o) {
		return pattern.toString().compareTo(((RustDestructuringExpression) o).pattern.toString());
	}

	@Override
	public int hashCode() {
		return 31 * super.hashCode() + Objects.hashCode(pattern);
	}

	@Override
	public boolean equals(Object obj) {
		return super.equals(obj) && Objects.equals(pattern, ((RustDestructuringExpression) obj).pattern);
	}
}
