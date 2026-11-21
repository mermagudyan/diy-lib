package dev.diylib.animation;

public enum Easing {
    LINEAR {
        @Override
        public double apply(double t) {
            return t;
        }
    },
    EASE_IN {
        @Override
        public double apply(double t) {
            return t * t * t;
        }
    },
    EASE_OUT {
        @Override
        public double apply(double t) {
            double inverse = 1.0 - t;
            return 1.0 - inverse * inverse * inverse;
        }
    },
    EASE_IN_OUT {
        @Override
        public double apply(double t) {
            return t < 0.5 ? 4.0 * t * t * t : 1.0 - Math.pow(-2.0 * t + 2.0, 3.0) / 2.0;
        }
    },
    SINE_IN_OUT {
        @Override
        public double apply(double t) {
            return -(Math.cos(Math.PI * t) - 1.0) / 2.0;
        }
    },
    BACK_OUT {
        @Override
        public double apply(double t) {
            double c1 = 1.70158;
            double c3 = c1 + 1.0;
            double inverse = t - 1.0;
            return 1.0 + c3 * inverse * inverse * inverse + c1 * inverse * inverse;
        }
    },
    ELASTIC_OUT {
        @Override
        public double apply(double t) {
            if (t == 0.0 || t == 1.0) {
                return t;
            }
            double c4 = (2.0 * Math.PI) / 3.0;
            return Math.pow(2.0, -10.0 * t) * Math.sin((t * 10.0 - 0.75) * c4) + 1.0;
        }
    },
    BOUNCE_OUT {
        @Override
        public double apply(double t) {
            double n1 = 7.5625;
            double d1 = 2.75;
            if (t < 1.0 / d1) {
                return n1 * t * t;
            }
            if (t < 2.0 / d1) {
                double shifted = t - 1.5 / d1;
                return n1 * shifted * shifted + 0.75;
            }
            if (t < 2.5 / d1) {
                double shifted = t - 2.25 / d1;
                return n1 * shifted * shifted + 0.9375;
            }
            double shifted = t - 2.625 / d1;
            return n1 * shifted * shifted + 0.984375;
        }
    },
    STEP {
        @Override
        public double apply(double t) {
            return t < 1.0 ? 0.0 : 1.0;
        }
    };

    public abstract double apply(double t);

    public double applyClamped(double t) {
        return apply(Math.max(0.0, Math.min(1.0, t)));
    }
}
