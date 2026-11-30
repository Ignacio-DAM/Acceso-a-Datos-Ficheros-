package ad.ra1.servicio;

public class ExcursionesException extends Exception {

    private static final long serialVersionUID = 1L;

    public ExcursionesException(String mensaje) {
        super(mensaje);
    }

    public ExcursionesException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
