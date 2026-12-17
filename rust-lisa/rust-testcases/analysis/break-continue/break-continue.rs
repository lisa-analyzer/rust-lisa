fn main() {
	// while with continue and break
	let mut i = 0;
	let mut s = 0;
	while i < 10 {
		i = i + 1;
		if i == 2 {
			continue;
		}
		if i == 5 {
			break;
		}
		s = s + 1;
	}
	// i = 5, s = 3

	// loop exited only through a break, which is the last expression of a block
	let mut a = 0;
	loop {
		a = a + 1;
		if a == 3 {
			break
		}
	}
	// a = 3

	// labeled break and continue
	let mut n = 0;
	'outer: loop {
		loop {
			n = n + 1;
			if n == 2 {
				continue 'outer;
			}
			if n == 4 {
				break 'outer;
			}
		}
	}
	// n = 4

	// break and continue as match arms
	let mut m = 0;
	loop {
		m = m + 1;
		match m {
			4 => break,
			_ => continue,
		}
	}
	// m = 4

	// for loop
	let mut f = 0;
	for k in 0..10 {
		if k == 2 {
			continue
		}
		f = f + 1;
		break;
	}
	// f = 1
}
