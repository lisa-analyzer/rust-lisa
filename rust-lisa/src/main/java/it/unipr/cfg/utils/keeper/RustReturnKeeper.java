package it.unipr.cfg.utils.keeper;

import it.unive.lisa.analysis.AbstractDomain;
import it.unive.lisa.analysis.AbstractLattice;
import it.unive.lisa.analysis.AnalysisState;
import it.unive.lisa.analysis.SemanticException;
import it.unive.lisa.analysis.StatementStore;
import it.unive.lisa.interprocedural.InterproceduralAnalysis;
import it.unive.lisa.program.cfg.CFG;
import it.unive.lisa.program.cfg.CodeLocation;
import it.unive.lisa.program.cfg.edge.Edge;
import it.unive.lisa.program.cfg.statement.Expression;
import it.unive.lisa.program.cfg.statement.Statement;
import it.unive.lisa.type.Untyped;
import it.unive.lisa.util.datastructures.graph.GraphVisitor;
import java.util.Objects;

/**
 * Rust return expression keeper. This expression is a placeholder for a return.
 * It is an Expression only to avoid changing to the return type of too many
 * methods in {@link it.unipr.frontend.visitor.RustCodeMemberVisitor}. The
 * returned value is kept in a field, and not as a sub-expression: a LiSA
 * expression belongs to the first statement it is given to, that must be the
 * return replacing this placeholder (e.g., to know the statement raising an
 * error in the value, as the {@code ?} operator does).
 *
 * @author <a href="mailto:vincenzo.arceri@unipr.it">Vincenzo Arceri</a>
 * @author <a href="mailto:simone.gazza@studenti.unipr.it">Simone Gazza</a>
 */
public class RustReturnKeeper extends Expression {

	private final Expression value;

	/**
	 * Builds the return expression.
	 *
	 * @param cfg      the {@link CFG} where this expression lies
	 * @param location the location where this expression is defined
	 * @param expr     the inner
	 */
	public RustReturnKeeper(CFG cfg, CodeLocation location,
			Expression expr) {
		super(cfg, location, Untyped.INSTANCE);
		this.value = expr;
	}

	/**
	 * Yields the returned value.
	 *
	 * @return the returned value
	 */
	public Expression getSubExpression() {
		return value;
	}

	@Override
	public <A extends AbstractLattice<A>, D extends AbstractDomain<A>> AnalysisState<A> forwardSemantics(
			AnalysisState<A> entryState,
			InterproceduralAnalysis<A, D> interprocedural,
			StatementStore<A> expressions)
			throws SemanticException {
		// Left intentionally blank. This expression is a placeholder for return
		// statement, but it is then substituted by Return and Ret statement
		// before starting the analysis.
		throw new IllegalStateException("A RustReturnKeeper was not changed to a Return or a Ret"
				+ "statement at line " + getLocation());
	}

	@Override
	public <V> boolean accept(
			GraphVisitor<CFG, Statement, Edge, V> visitor,
			V tool) {
		return visitor.visit(tool, getCFG(), this);
	}

	@Override
	public String toString() {
		return "return(" + value + ")";
	}

	@Override
	public int hashCode() {
		return 31 * super.hashCode() + Objects.hashCode(value);
	}

	@Override
	public boolean equals(Object obj) {
		return super.equals(obj) && Objects.equals(value, ((RustReturnKeeper) obj).value);
	}

	@Override
	protected int compareSameClass(Statement o) {
		return value.compareTo(((RustReturnKeeper) o).value);
	}
}
