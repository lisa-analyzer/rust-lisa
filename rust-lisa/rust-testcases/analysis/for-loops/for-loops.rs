fn main() {
	let mut s = 0;
	for i in 0..3 {
		for j in 0..2 {
			s = s + i + j;
		}
	}
	for k in 0..4 {
		s = s + k;
	}
	let t = s; // reachable
}
