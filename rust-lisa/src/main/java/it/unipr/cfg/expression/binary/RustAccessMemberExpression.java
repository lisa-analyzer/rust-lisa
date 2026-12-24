package it.unipr.cfg.expression.binary;

import it.unipr.cfg.type.composite.RustRangeType;
import it.unive.lisa.analysis.AbstractDomain;
import it.unive.lisa.analysis.AbstractLattice;
import it.unive.lisa.analysis.Analysis;
import it.unive.lisa.analysis.AnalysisState;
import it.unive.lisa.analysis.SemanticException;
import it.unive.lisa.analysis.StatementStore;
import it.unive.lisa.interprocedural.InterproceduralAnalysis;
import it.unive.lisa.program.Global;
import it.unive.lisa.program.cfg.CFG;
import it.unive.lisa.program.cfg.CodeLocation;
import it.unive.lisa.program.cfg.statement.BinaryExpression;
import it.unive.lisa.program.cfg.statement.Expression;
import it.unive.lisa.program.cfg.statement.Statement;
import it.unive.lisa.symbolic.SymbolicExpression;
import it.unive.lisa.symbolic.heap.AccessChild;
import it.unive.lisa.symbolic.heap.HeapDereference;
import it.unive.lisa.type.Type;

/**
 * Rust access to member expression (e.g., x.y).
 * 
 * @author <a href="mailto:vincenzo.arceri@unipr.it">Vincenzo Arceri</a>
 * @author <a href="mailto:simone.gazza@studenti.unipr.it">Simone Gazza</a>
 */
public class RustAccessMemberExpression extends BinaryExpression {

	/**
	 * Builds the access to member expression.
	 * 
	 * @param cfg      the {@link CFG} where this expression lies
	 * @param location the location where this expression is defined
	 * @param left     the left-hand side of this expression
	 * @param right    the right-hand side of this expression
	 */
	public RustAccessMemberExpression(CFG cfg, CodeLocation location, Expression left, Expression right) {
		super(cfg, location, ".", right.getStaticType(), left, right);
	}

	@Override
	public String toString() {
		return getSubExpressions()[0] + "." + getSubExpressions()[1];
	}

	@Override
	public <A extends AbstractLattice<A>, D extends AbstractDomain<A>> AnalysisState<A> fwdBinarySemantics(
			InterproceduralAnalysis<A, D> interprocedural,
			AnalysisState<A> state,
			SymbolicExpression left,
			SymbolicExpression right,
			StatementStore<A> expressions)
			throws SemanticException {
		return access(interprocedural.getAnalysis(), state, left, right, 0);
	}

	/**
	 * The maximum number of references that are automatically dereferenced to
	 * reach a struct.
	 */
	private static final int MAX_AUTO_DEREFS = 8;

	private <A extends AbstractLattice<A>, D extends AbstractDomain<A>> AnalysisState<A> access(
			Analysis<A, D> analysis,
			AnalysisState<A> state,
			SymbolicExpression receiver,
			SymbolicExpression field,
			int derefs)
			throws SemanticException {
		AnalysisState<A> result = state.bottomExecution();

		// as for objects in LiSA, a struct is reached through a pointer to
		// its memory location: the field is a child of the dereferenced value
		for (Type runtimeType : analysis.getRuntimeTypesOf(state, receiver, this)) {
			if (!runtimeType.isPointerType())
				continue;

			Type structType = runtimeType.asPointerType().getInnerType();
			if (structType.isPointerType()) {
				// a reference to a struct (e.g., p.x with p = &a): as Rust
				// does, the reference is dereferenced automatically
				if (derefs < MAX_AUTO_DEREFS) {
					HeapDereference deref = new HeapDereference(structType, receiver, getLocation());
					for (SymbolicExpression location : analysis.rewrite(state, deref, this))
						result = result.lub(access(analysis, state, location, field, derefs + 1));
				}
				continue;
			}

			// only structs, and ranges (whose fields are start and end, see
			// RustRangeExpression), have fields (field-insensitive heaps might
			// also yield pointers to the types of the fields)
			if (!structType.isUnitType() && !(structType instanceof RustRangeType))
				continue;

			Type accessChildType = getStaticType();
			if (accessChildType.isUntyped() && structType.isUnitType()) {
				// check whether we can do better than assigning Untyped to
				// the expression
				Global g = structType.asUnitType().getUnit().getInstanceGlobal(field.toString(), true);
				if (g != null)
					accessChildType = g.getStaticType();
			}

			HeapDereference container = new HeapDereference(structType, receiver, getLocation());
			AccessChild accessChild = new AccessChild(accessChildType, container, field, getLocation());
			result = result.lub(analysis.smallStepSemantics(state, accessChild, this));
		}

		return result;
	}

	@Override
	protected int compareSameClassAndParams(Statement o) {
		return 0; // no extra fields to compare
	}
}
