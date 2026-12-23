package it.unipr.libraries.loader;

/**
 * A type written in a library specification.
 *
 * @author <a href="mailto:vincenzo.arceri@unipr.it">Vincenzo Arceri</a>
 */
public interface Type {

	/**
	 * Yields the LiSA type denoted by this type.
	 *
	 * @return the LiSA type
	 */
	it.unive.lisa.type.Type toLiSAType();
}
