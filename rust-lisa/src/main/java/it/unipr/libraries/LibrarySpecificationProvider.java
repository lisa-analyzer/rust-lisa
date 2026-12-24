package it.unipr.libraries;

import io.github.classgraph.ClassGraph;
import io.github.classgraph.ScanResult;
import it.unipr.libraries.LibrarySpecificationParser.LibraryCreationException;
import it.unipr.libraries.LibrarySpecificationParser.LibraryParsingException;
import it.unipr.libraries.loader.ClassDef;
import it.unipr.libraries.loader.Library;
import it.unipr.libraries.loader.Runtime;
import it.unipr.rust.antlr.LibraryDefinitionLexer;
import it.unipr.rust.antlr.LibraryDefinitionParser;
import it.unive.lisa.program.Program;
import it.unive.lisa.program.Unit;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.antlr.v4.runtime.BaseErrorListener;
import org.antlr.v4.runtime.CharStream;
import org.antlr.v4.runtime.CharStreams;
import org.antlr.v4.runtime.CommonTokenStream;
import org.antlr.v4.runtime.RecognitionException;
import org.antlr.v4.runtime.Recognizer;
import org.apache.commons.lang3.tuple.Pair;

/**
 * The models of the code outside the crate (e.g., {@code std::cmp::max}, or
 * {@code abs} of {@code i32}), read from the library specifications in
 * {@value #LIBS_FOLDER}. A model is added to a program when the program refers
 * to it (see {@link #importUnit(Program, String)}): a library when the program
 * refers to its module, a class of a primitive type when the program refers to
 * the type or calls a method with the name of one of its methods (see
 * {@link #importClassesWithMethod(Program, String)}). A call to a function or
 * to a method that is not modeled is a call to code that is not in the program.
 *
 * @author <a href="mailto:vincenzo.arceri@unipr.it">Vincenzo Arceri</a>
 */
public class LibrarySpecificationProvider {

	/**
	 * The folder of the resources holding the library specifications.
	 */
	public static final String LIBS_FOLDER = "/rust-libraries/";

	private static final Map<String, ClassDef> AVAILABLE_CLASSES = new TreeMap<>();

	private static final Map<String, Library> AVAILABLE_LIBS = new TreeMap<>();

	private static final Collection<String> LOADED_UNITS = new HashSet<>();

	private LibrarySpecificationProvider() {
		// only static members
	}

	/**
	 * Clears the models read by {@link #load()}, so that the programs built one
	 * after another do not interfere with each other.
	 */
	public static void clearAll() {
		AVAILABLE_CLASSES.clear();
		AVAILABLE_LIBS.clear();
		LOADED_UNITS.clear();
	}

	/**
	 * Reads the library specifications, making their classes and libraries
	 * available to the program that is built next.
	 *
	 * @throws LibraryParsingException  if a specification cannot be read
	 * @throws LibraryCreationException if a class or a library is defined twice
	 */
	public static void load() {
		clearAll();
		List<String> paths;
		try (ScanResult scanResult = new ClassGraph().acceptPaths(LIBS_FOLDER).scan()) {
			paths = new ArrayList<>(scanResult.getAllResources().getPaths());
		}
		// the specifications are always read in the same order
		paths.sort(null);

		for (String path : paths) {
			// the returned paths are relative
			Pair<Runtime, Collection<Library>> spec = readFile("/" + path);
			for (ClassDef cls : spec.getLeft().getClasses())
				if (AVAILABLE_CLASSES.putIfAbsent(cls.getName(), cls) != null)
					throw new LibraryCreationException("Class " + cls.getName() + " is defined twice");
			for (Library library : spec.getRight())
				if (AVAILABLE_LIBS.putIfAbsent(library.getName(), library) != null
						|| AVAILABLE_CLASSES.containsKey(library.getName()))
					throw new LibraryCreationException("Library " + library.getName() + " is defined twice");
		}
	}

	private static Pair<Runtime, Collection<Library>> readFile(String file) {
		try (InputStream stream = LibrarySpecificationProvider.class.getResourceAsStream(file)) {
			return readSpecification(file, CharStreams.fromStream(stream, StandardCharsets.UTF_8));
		} catch (IOException e) {
			throw new LibraryParsingException(file, e);
		}
	}

	/**
	 * Reads the classes and the libraries of a library specification.
	 *
	 * @param file the path of the specification
	 * @param text the text of the specification
	 *
	 * @return the classes and the libraries
	 *
	 * @throws LibraryParsingException if the specification cannot be read
	 */
	static Pair<Runtime, Collection<Library>> readSpecification(String file, CharStream text) {
		LibraryDefinitionLexer lexer = new LibraryDefinitionLexer(text);
		LibraryDefinitionParser parser = new LibraryDefinitionParser(new CommonTokenStream(lexer));
		BaseErrorListener errors = new BaseErrorListener() {
			@Override
			public void syntaxError(Recognizer<?, ?> recognizer, Object offendingSymbol, int line,
					int charPositionInLine, String msg, RecognitionException e) {
				throw new LibraryParsingException(file, line + ":" + charPositionInLine + ": " + msg);
			}
		};
		lexer.removeErrorListeners();
		lexer.addErrorListener(errors);
		parser.removeErrorListeners();
		parser.addErrorListener(errors);
		return new LibrarySpecificationParser(file).visitFile(parser.file());
	}

	/**
	 * Yields the names of the classes and of the libraries read by
	 * {@link #load()}.
	 *
	 * @return the names of the primitive types of the classes (e.g.,
	 *             {@code i32}) and the paths of the modules of the libraries
	 *             (e.g., {@code std::cmp})
	 */
	public static Collection<String> getAvailableUnits() {
		Collection<String> names = new ArrayList<>(AVAILABLE_CLASSES.keySet());
		names.addAll(AVAILABLE_LIBS.keySet());
		return names;
	}

	/**
	 * Yields whether there is a class or a library with the given name.
	 *
	 * @param name the name of a primitive type (e.g., {@code i32}), or the path
	 *                 of a module (e.g., {@code std::cmp})
	 *
	 * @return whether there is a class or a library with that name
	 */
	public static boolean isAvailable(String name) {
		return AVAILABLE_CLASSES.containsKey(name) || AVAILABLE_LIBS.containsKey(name);
	}

	/**
	 * Yields whether there is a library for the module with the given path,
	 * with a function with the given name.
	 *
	 * @param library the path of the module (e.g., {@code std::cmp})
	 * @param name    the name of the function (e.g., {@code max})
	 *
	 * @return whether the library has a function with that name
	 */
	public static boolean isFunctionAvailable(String library, String name) {
		return AVAILABLE_LIBS.containsKey(library)
				&& AVAILABLE_LIBS.get(library).getMethods().stream().anyMatch(m -> m.getName().equals(name));
	}

	/**
	 * Yields whether the class or the library with the given name has been
	 * added to the program built after {@link #load()} (see
	 * {@link #importUnit(Program, String)}).
	 *
	 * @param name the name of a class (e.g., {@code i32}), or the path of a
	 *                 module (e.g., {@code std::cmp})
	 *
	 * @return whether the class or the library has been added
	 */
	public static boolean isImported(String name) {
		return LOADED_UNITS.contains(name);
	}

	/**
	 * Adds the class or the library with the given name to the given program,
	 * if there is one and the program has no other unit with that name (e.g., a
	 * module of the crate).
	 *
	 * @param program the program
	 * @param name    the name of a primitive type (e.g., {@code i32}), or the
	 *                    path of a module (e.g., {@code std::cmp})
	 *
	 * @return the unit of the class or of the library, or {@code null} if there
	 *             is none with that name, or the program has another unit with
	 *             that name
	 */
	public static Unit importUnit(Program program, String name) {
		if (LOADED_UNITS.contains(name))
			return program.getUnit(name);
		if (!isAvailable(name) || program.getUnit(name) != null)
			return null;

		LOADED_UNITS.add(name);
		if (AVAILABLE_CLASSES.containsKey(name))
			return AVAILABLE_CLASSES.get(name).toLiSAUnit(program);
		return AVAILABLE_LIBS.get(name).toLiSAUnit(program);
	}

	/**
	 * Adds to the given program the classes with an instance method with the
	 * given name (e.g., the ones of the signed integer types for {@code abs}),
	 * as the type of the receiver of a method call is not known when the call
	 * is built (e.g., {@code x.abs()}).
	 *
	 * @param program the program
	 * @param name    the name of the method
	 */
	public static void importClassesWithMethod(Program program, String name) {
		for (ClassDef cls : AVAILABLE_CLASSES.values())
			if (cls.getMethods().stream().anyMatch(m -> m.isInstance() && m.getName().equals(name)))
				importUnit(program, cls.getName());
	}
}
