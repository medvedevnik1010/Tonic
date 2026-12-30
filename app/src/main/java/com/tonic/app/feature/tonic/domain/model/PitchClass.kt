package com.tonic.app.feature.tonic.domain.model

/**
 * The twelve pitch classes of equal temperament, ordered from C (0) to B (11).
 *
 * [semitone] is the pitch-class offset in semitones from C.
 */
enum class PitchClass(val semitone: Int) {
    C(0),
    C_SHARP(1),
    D(2),
    D_SHARP(3),
    E(4),
    F(5),
    F_SHARP(6),
    G(7),
    G_SHARP(8),
    A(9),
    A_SHARP(10),
    B(11),
}
