package it.unipr.cfg.program.cfg;

import it.unipr.cfg.expression.comparison.RustAndExpression;
import it.unipr.cfg.expression.literal.RustUnitLiteral;
import it.unipr.cfg.expression.unary.RustDestructuringExpression;
import it.unipr.cfg.expression.unary.RustTryExpression;
import it.unipr.cfg.statement.assignment.RustLetAssignment;
import it.unipr.cfg.statement.controlflow.RustReturn;
import it.unipr.cfg.type.primitive.RustUnitType;
import it.unipr.cfg.utils.keeper.RustReturnKeeper;
import it.unive.lisa.program.cfg.CFG;
import it.unive.lisa.program.cfg.CodeLocation;
import it.unive.lisa.program.cfg.CodeMemberDescriptor;
import it.unive.lisa.program.cfg.VariableTableEntry;
import it.unive.lisa.program.cfg.controlFlow.Loop;
import it.unive.lisa.program.cfg.edge.Edge;
import it.unive.lisa.program.cfg.edge.FalseEdge;
import it.unive.lisa.program.cfg.edge.SequentialEdge;
import it.unive.lisa.program.cfg.edge.TrueEdge;
import it.unive.lisa.program.cfg.statement.Assignment;
import it.unive.lisa.program.cfg.statement.Expression;
import it.unive.lisa.program.cfg.statement.NaryExpression;
import it.unive.lisa.program.cfg.statement.NoOp;
import it.unive.lisa.program.cfg.statement.Ret;
import it.unive.lisa.program.cfg.statement.Return;
import it.unive.lisa.program.cfg.statement.Statement;
import it.unive.lisa.program.cfg.statement.VariableRef;
import it.unive.lisa.type.Type;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.antlr.v4.runtime.ParserRuleContext;
import org.apache.commons.lang3.tuple.Pair;

/**
 * Implementation of a CFG of Rust.
 * 
 * @author <a href="mailto:vincenzo.arceri@unipr.it">Vincenzo Arceri</a>
 * @author <a href="mailto:simone.gazza@studenti.unipr.it">Simone Gazza</a>
 */
public class RustCFG extends CFG {
	private final boolean unsafe;

	/**
	 * The conditions of the loops of this cfg.
	 */
	private final Collection<Statement> loopConditions = new HashSet<>();

	/**
	 * The names of the local variables of this cfg whose address is taken
	 * (e.g., {@code &x}): they are stored in memory cells, see
	 * {@link it.unipr.cfg.expression.RustVariableRef}.
	 */
	private final Set<String> borrowedVariables = new HashSet<>();

	/**
	 * Yields a CFG from a descriptor.
	 * 
	 * @param descriptor the descriptor of this CFG
	 * @param unsafe     the decorator unsafe
	 */
	public RustCFG(CodeMemberDescriptor descriptor, boolean unsafe) {
		super(descriptor);
		this.unsafe = unsafe;
	}

	/**
	 * Deletes a node that is a leaf node (e.g. a terminating node) in the CFG,
	 * putting a different node in the same place.
	 * 
	 * @param rustCFG the CFG that needs to be updated
	 * @param oldNode the node that needs to be deleted from the tree
	 * @param newNode the new node that need to be inserted
	 */
	private void switchLeafNodes(Statement oldNode, Statement newNode) {
		for (Edge e : getNodeList().getIngoingEdges(oldNode)) {
			Edge newEdge = e.newInstance(e.getSource(), newNode);
			Edge edgeReference = getEdgeConnecting(e.getSource(), e.getDestination());
			getNodeList().removeEdge(edgeReference);
			addEdge(newEdge);
		}

		getOutgoingEdges(oldNode).forEach(edge -> getNodeList().removeEdge(edge));
		getNodeList().removeNode(oldNode);

		// the new node takes the place of the old one also as entrypoint
		if (getEntrypoints().remove(oldNode))
			getEntrypoints().add(newNode);

		// and in the scopes of the variables
		for (VariableTableEntry variable : getDescriptor().getVariables()) {
			if (variable.getScopeStart() == oldNode)
				variable.setScopeStart(newNode);
			if (variable.getScopeEnd() == oldNode)
				variable.setScopeEnd(newNode);
		}
	}

	/**
	 * Keeps visible the variables whose scope ended at a {@link NoOp}, if
	 * {@link #simplify()} moved its end to a statement declaring a variable
	 * with the same name (e.g., {@code let i = 10;} following {@code for i in
	 * 0..3 { }}): they would be forgotten after it, while they are the variable
	 * it declares.
	 *
	 * @param moved the variables whose scope ended at a {@link NoOp}
	 */
	private static void keepRedeclaredVariables(List<VariableTableEntry> moved) {
		for (VariableTableEntry variable : moved)
			if (variable.getScopeEnd() != null && declares(variable.getScopeEnd(), variable.getName()))
				variable.setScopeEnd(null);
	}

	/**
	 * Yields whether the given statement declares a variable with the given
	 * name.
	 *
	 * @param statement the statement
	 * @param name      the name of the variable
	 *
	 * @return {@code true} if {@code statement} is a {@code let} of a variable
	 *             named {@code name} or a pattern binding it
	 */
	private static boolean declares(Statement statement, String name) {
		if (statement instanceof RustLetAssignment) {
			Expression left = ((RustLetAssignment) statement).getLeft();
			return left instanceof VariableRef && ((VariableRef) left).getName().equals(name);
		}
		if (statement instanceof RustAndExpression)
			// a pattern with a condition, in a match arm
			return declares(((RustAndExpression) statement).getLeft(), name);
		if (statement instanceof RustDestructuringExpression)
			return ((RustDestructuringExpression) statement).getPattern().getBindings().contains(name);
		return false;
	}

	/**
	 * Yields whether the given expression contains a {@code ?} operator.
	 * 
	 * @param expr the expression
	 * 
	 * @return whether {@code expr} contains a {@code ?} operator
	 */
	private static boolean hasTryOperator(Expression expr) {
		if (expr instanceof RustTryExpression)
			return true;
		if (expr instanceof NaryExpression)
			for (Expression sub : ((NaryExpression) expr).getSubExpressions())
				if (hasTryOperator(sub))
					return true;
		return false;
	}

	/**
	 * Perform a lot of operation needed in order to prepare the CFG for the
	 * use.
	 * 
	 * @param rustCFG    the CFG that needs to be updated
	 * @param ctx        the context in which to operate
	 * @param returnType the return type of this CFG (e.g. return type of a
	 *                       function)
	 * 
	 * @return the ready-to-use CFG
	 */
	private void prepareCFG(ParserRuleContext ctx) {
		Collection<Statement> nodes = getNodes();

		// Substitute exit points wit
		if (getDescriptor().getReturnType() instanceof RustUnitType) {
			Ret ret = new Ret(this, getDescriptor().getLocation());

			// Add possible missing ret as final instruction
			if (getAllExitpoints().isEmpty()) {
				Set<Statement> exitNodes = nodes
						.stream()
						.filter(n -> followersOf(n).isEmpty())
						.collect(Collectors.toSet());

				for (Statement exit : exitNodes) {
					addNode(ret);
					addEdge(new SequentialEdge(exit, ret));
				}
			} else
				addNode(ret);

			// Substitute return with ret nodes
			List<Pair<Statement, Statement>> toSwitchList = new ArrayList<>();
			for (Statement node : nodes) {
				if (node instanceof RustReturnKeeper) {
					RustReturnKeeper rustReturn = (RustReturnKeeper) node;

					// The value inside the return is null iff the return was
					// empty or has a RustUnitLiteral
					if (rustReturn.getSubExpression() instanceof RustUnitLiteral) {
						NoOp noOp = new NoOp(this, node.getLocation());
						toSwitchList.add(Pair.of(node, noOp));
					}
					// Here the return type of the expression is void but the
					// expression actually do something, so we add a last node
					// that evaluates the inner expression (in case of
					// side-effects)
					else {
						Expression expr = rustReturn.getSubExpression();
						toSwitchList.add(Pair.of(node, expr));
					}
				}
			}

			for (Pair<Statement, Statement> toSwitch : toSwitchList) {
				addNode(toSwitch.getRight());
				switchLeafNodes(toSwitch.getLeft(), toSwitch.getRight());
				addEdge(new SequentialEdge(toSwitch.getRight(), ret));
			}

		}
		// Substitute inner RustExplicitReturn with return statements
		else {
			List<Statement> nonNoOpNodes = nodes.stream().filter(n -> !(n instanceof NoOp))
					.collect(Collectors.toList());
			if (nonNoOpNodes.size() == 1) {
				// AdjacencyMatrix<Statement, Edge, CFG> adj =
				// getAdjacencyMatrix();
				Statement node = nonNoOpNodes.get(0);
				getEdges().forEach(e -> getNodeList().removeEdge(e));
				getNodes().forEach(n -> getNodeList().removeNode(n));
				addNode(node);
			}

			// Add return to exit node if it's the only stmt
			if (getNodes().size() == 1) {
				// the nodes before removing the no-op ones are stale
				Statement onlyNode = getNodes().iterator().next();

				NoOp noOp = new NoOp(this, getDescriptor().getLocation());
				addNode(noOp, true);
				getEntrypoints().remove(onlyNode);

				addEdge(new SequentialEdge(noOp, onlyNode));
			}

			List<Pair<Statement, Statement>> toSwitchList = new ArrayList<>();
			Map<Statement, Return> yields = new HashMap<>();
			CodeLocation location = getDescriptor().getLocation();
			for (Statement stmt : nodes)
				if (stmt instanceof RustReturnKeeper) {
					Expression value = ((RustReturnKeeper) stmt).getSubExpression();

					if (!hasTryOperator(value))
						toSwitchList.add(Pair.of(stmt, new RustReturn(this, location, value)));
					else {
						// the residual of a ? operator must be caught by the
						// statement containing it, that cannot be a return:
						// the value is assigned before returning, as
						// CFGTweaker.splitProtectedYields does
						String name = "yield@" + value.getLocation();
						Type type = value.getStaticType();
						Assignment assign = new Assignment(this, value.getLocation(),
								new VariableRef(this, value.getLocation(), name, type), value);
						toSwitchList.add(Pair.of(stmt, assign));
						yields.put(assign, new RustReturn(this, location, new VariableRef(this, location, name, type)));
					}
				}

			for (Pair<Statement, Statement> toSwitch : toSwitchList) {
				addNode(toSwitch.getRight());
				switchLeafNodes(toSwitch.getLeft(), toSwitch.getRight());
				getNodeList().removeNode(toSwitch.getLeft());

				Return ret = yields.get(toSwitch.getRight());
				if (ret != null) {
					addNode(ret);
					addEdge(new SequentialEdge(toSwitch.getRight(), ret));
				}
			}
		}

		List<VariableTableEntry> endingAtNoOps = getDescriptor().getVariables()
				.stream()
				.filter(variable -> variable.getScopeEnd() instanceof NoOp)
				.collect(Collectors.toList());
		simplify();
		keepRedeclaredVariables(endingAtNoOps);

		Set<Edge> toRemove = new HashSet<>();
		Set<Edge> toAdd = new HashSet<>();

		for (Edge e : getEdges())
			if (e instanceof TrueEdge) {
				Collection<Edge> outgoingEdges = getOutgoingEdges(e.getSource());
				for (Edge outgoing : outgoingEdges) {
					if (outgoing instanceof FalseEdge && outgoing.getSource().equals(e.getSource())
							&& outgoing.getDestination().equals(e.getDestination())) {
						toRemove.add(e);
						toRemove.add(outgoing);

						toAdd.add(new SequentialEdge(e.getSource(), e.getDestination()));
					}
				}
			}

		toRemove.forEach(r -> getNodeList().removeEdge(r));
		toAdd.forEach(a -> getNodeList().addEdge(a));

		// Removing nodes that are not in the graph
		getEntrypoints().removeIf(entry -> !containsNode(entry));

		removeUnreachableNodes();
	}

	/**
	 * Removes the nodes that cannot be reached from the entrypoints of this
	 * cfg, e.g., the statements following a {@code return}: they are never
	 * executed, hence they are not analyzed.
	 */
	private void removeUnreachableNodes() {
		Set<Statement> reachable = new HashSet<>();
		Deque<Statement> ws = new LinkedList<>(getEntrypoints());
		while (!ws.isEmpty()) {
			Statement current = ws.pop();
			if (reachable.add(current))
				followersOf(current).forEach(ws::push);
		}

		List<Statement> unreachable = getNodes().stream().filter(node -> !reachable.contains(node))
				.collect(Collectors.toList());
		unreachable.forEach(getNodeList()::removeNode);
	}

	/**
	 * Registers the condition of a loop of this cfg. The {@link Loop} is built
	 * when the cfg is finalized: LiSA applies widening only at the conditions
	 * of loops.
	 * 
	 * @param condition the condition of the loop
	 */
	public void addLoopCondition(Statement condition) {
		loopConditions.add(condition);
	}

	/**
	 * Registers a local variable of this cfg whose address is taken.
	 * 
	 * @param name the name of the variable
	 */
	public void addBorrowedVariable(String name) {
		borrowedVariables.add(name);
	}

	/**
	 * Yields whether the address of the given local variable of this cfg is
	 * taken somewhere in its body.
	 * 
	 * @param name the name of the variable
	 * 
	 * @return {@code true} if the address of the variable is taken
	 */
	public boolean isBorrowed(String name) {
		return borrowedVariables.contains(name);
	}

	/**
	 * Builds the {@link Loop}s of this cfg, once its nodes are final. The body
	 * of a loop is made of the nodes that reach the condition again from its
	 * true branch, without passing through it (hence a {@code break} is not
	 * part of it, while a {@code continue} is), and its follower is the
	 * destination of the false branch of its condition, if any (a {@code loop}
	 * is exited only through its {@code break}s).
	 */
	private void buildLoops() {
		for (Statement condition : loopConditions) {
			if (!containsNode(condition))
				continue;

			Statement follower = null;
			Set<Statement> reachable = new HashSet<>();
			Deque<Statement> ws = new LinkedList<>();
			for (Edge e : getOutgoingEdges(condition))
				if (e instanceof FalseEdge)
					follower = e.getDestination();
				else
					ws.push(e.getDestination());
			while (!ws.isEmpty()) {
				Statement current = ws.pop();
				if (current != condition && reachable.add(current))
					followersOf(current).forEach(ws::push);
			}

			Set<Statement> body = new HashSet<>();
			predecessorsOf(condition).stream().filter(reachable::contains).forEach(ws::push);
			while (!ws.isEmpty()) {
				Statement current = ws.pop();
				if (current != condition && body.add(current))
					predecessorsOf(current).forEach(ws::push);
			}

			getDescriptor().addControlFlowStructure(new Loop(getNodeList(), condition, follower, body));
		}
	}

	/**
	 * Yields the decorator unsafe of this function.
	 * 
	 * @return true if the function is unsafe
	 */
	public boolean isUnsafe() {
		return unsafe;
	}

	/**
	 * Perform the operations needed for preparing the CFG for the use.
	 * 
	 * @param ctx the context in which to operate
	 */
	public void finalize(ParserRuleContext ctx) {
		prepareCFG(ctx);
		buildLoops();
	}
}
