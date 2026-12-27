package info.mudbourn.mmseconomy.market;

public final class ServerShop {

    private static boolean open = true;

    private ServerShop() {
    }

    public static boolean isOpen() {
        return open;
    }

    public static void close() {
        open = false;
    }
}
