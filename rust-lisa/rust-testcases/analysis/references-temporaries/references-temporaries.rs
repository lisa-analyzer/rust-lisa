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

	// references to references to values: each reference has its temporary
	let rr = &&6;
	let e = **rr; // 6
	let q = & &5;
	let f = **q; // 5
	let t = &&&4;
	let g = ***t; // 4
	let n = &&(w + 1);
	let h = **n; // 8
	let mut i = 0;
	if rr == &&6 {
		i = 1;
	}
	let mut j = 0;
	if rr == &&7 {
		j = 1;
	}
}
