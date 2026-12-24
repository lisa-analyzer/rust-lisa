package it.unipr.cfg.statement.assignment;

import it.unipr.cfg.RustTyper;
import it.unive.lisa.analysis.AbstractDomain;
import it.unive.lisa.analysis.AbstractLattice;
import it.unive.lisa.analysis.AnalysisState;
import it.unive.lisa.analysis.SemanticException;
import it.unive.lisa.analysis.StatementStore;
import it.unive.lisa.interprocedural.InterproceduralAnalysis;
import it.unive.lisa.program.cfg.CFG;
import it.unive.lisa.program.cfg.CodeLocation;
import it.unive.lisa.program.cfg.statement.Assignment;
import it.unive.lisa.program.cfg.statement.Expression;
import it.unive.lisa.symbolic.SymbolicExpression;
import it.unive.lisa.type.Type;
import java.util.Set;

/**
 * Rust assignment expression (e.g., x = y).
 * 
 * @author <a href="mailto:vincenzo.arceri@unipr.it">Vincenzo Arceri</a>
 * @author <a href="mailto:simone.gazza@studenti.unipr.it">Simone Gazza</a>
 */
public class RustAssignment extends Assignment {

	/**
	 * Builds the assignment expression.
	 * 
	 * @param cfg      the {@link CFG} where this expression lies
	 * @param location the location where this expression is defined
	 * @param left     the left-hand side of this expression
	 * @param type     the type of this expression
	 * @param right    the right-hand side of this expression
	 */
	public RustAssignment(CFG cfg, CodeLocation location,
			Expression left, Type type, Expression right) {
		super(cfg, location, type, left, right);
	}

	@Override
	public <A extends AbstractLattice<A>, D extends AbstractDomain<A>> AnalysisState<A> fwdBinarySemantics(
			InterproceduralAnalysis<A, D> interprocedural,
			AnalysisState<A> state,
			SymbolicExpression left,
			SymbolicExpression right,
			StatementStore<A> expressions)
			throws SemanticException {
		// a literal without a suffix has the type of the assigned place (e.g.,
		// 2.5 in x = 2.5; with x: f32)
		Set<Type> types = interprocedural.getAnalysis().getRuntimeTypesOf(state, left, this);
		if (types.size() == 1)
			right = RustTyper.typeLiterals(right, types.iterator().next());
		return super.fwdBinarySemantics(interprocedural, state, left, right, expressions);
	}
}
