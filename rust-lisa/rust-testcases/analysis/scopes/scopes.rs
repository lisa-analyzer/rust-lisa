struct P {
	x : i32
}

fn main() {
	let a = 1;

	// a block
	let mut b = 0;
	{
		let p = P { x : 2 };
		let q = &a;
		b = p.x + *q;
	}

	// loops: the variables of the pattern, the iterator and the ones of the body
	let mut c = 0;
	for (u, v) in [(1, 2), (3, 4)] {
		let w = u * v;
		c = w;
	}
	let mut d = 0;
	while d < 3 {
		let e = d + 1;
		d = e;
	}
	let mut f = 0;
	loop {
		let g = 5;
		if g > 0 {
			f = g;
			break;
		}
	}

	// a variable declared again after its scope
	for i in 0..3 {
		let j = i;
	}
	let i = 10;

	// conditionals and patterns
	let mut h = 0;
	if a > 0 {
		let k = 6;
		h = k;
	} else {
		let l = 7;
		h = l;
	}
	let t = (8, 9);
	let mut m = 0;
	if let (n, 9) = t {
		m = n;
	}
	let mut o = 0;
	match a + 1 {
		r if r > 5 => o = r,
		s => {
			let y = s * 2;
			o = y;
		}
	}
	let mut z = 0;
	while let (aa, 9) = t {
		z = aa;
		break;
	}

	// only a, b, c, d, f, i, h, t, m, o and z are visible here
	let last = a;
}
