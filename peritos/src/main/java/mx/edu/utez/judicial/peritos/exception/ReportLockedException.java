package mx.edu.utez.judicial.peritos.exception;

public class ReportLockedException extends BusinessRuleException {

    public ReportLockedException() {
        super("El dictamen ya se envió y no se puede modificar.");
    }
}
