fn main() {
	// references to values are references to temporaries
	let k = &5;
	let a = *k; // 5
	let w = 7;
	let m = &(w + 1);
	let b = *m; // 8

	// references to references
	let r = &&w;
	let c = **r; // 7
	let mut x = 1;
	let s = &&mut x;
	**s = 9;
	let d = x; // 9
}
