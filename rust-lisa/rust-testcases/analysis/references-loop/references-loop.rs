fn main() {
	let mut i = 0;
	let mut s = 0;
	while i < 3 {
		let r = &mut s;
		*r += i;
		i += 1;
	}
	// s = 3
}
