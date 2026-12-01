package info.mudbourn.mmseconomy.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import info.mudbourn.mmseconomy.MmsEconomy;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public final class EconomyConfig {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static final String FILE_NAME = "mms_economy.json";

    // Hard cap on a wallet balance in Pice; 0 means the long range is the only limit.
    public long maxBalance = 0L;

    // Pice a fresh player wallet starts with.
    public long startingBalance = 0L;

    // Whether /pay is available to players.
    public boolean payEnabled = true;

    // Whether wholesale deals are available to players.
    public boolean dealEnabled = true;

    // Ticks a pending bill or loan request survives before it times out (1200 = 60 seconds).
    public int dealTimeoutTicks = 1200;

    // In-game days a wholesale order may wait for the seller before it expires and refunds.
    public int wholesaleOrderDays = 3;

    // Whether the marketplace tabs and listings are active.
    public boolean marketEnabled = true;

    // Whether the read-only wallet readout draws on the inventory screen.
    public boolean walletHudEnabled = true;

    // Pice that make one Colt.
    public int piceToColtRatio = 100;

    // Blocks a player may be from a bank block to use it.
    public int bankRange = 8;

    // Blocks within which a player opening the hub claims a bank block as occupant.
    public int bankOccupancyRange = 2;

    // Blocks a buyer may be from a listing's depot to buy from it.
    public int depotRange = 8;

    // Blocks a buyer may be from a shop's online owner to buy from it.
    public int shopOwnerRange = 5;

    // Blocks a buyer may be from a shop's market depot to buy from it.
    public int shopMarketRange = 15;

    // Vertical blocks a depot may sit above or below the reaching player, so it can be hidden underground.
    public int shopVerticalRange = 5;

    // Flat Pice sink charged when a player acquires a new depot.
    public long shopSetupFeePice = 1500L;

    // Blocks on every axis a shop display may be from its depot before it despawns.
    public int displayDepotRange = 35;

    // Pice charged for buying a shop mannequin in the Shops tab.
    public long displayMannequinFeePice = 300L;

    // Pice charged for buying a shop frame in the Shops tab.
    public long displayFrameFeePice = 50L;

    // Pice charged for buying a shop shelf in the Shops tab.
    public long displayShelfFeePice = 100L;

    // Pice charged for buying a shop showcase in the Shops tab.
    public long displayShowcaseFeePice = 150L;

    // Whether transaction taxes are collected at all.
    public boolean taxEnabled = true;

    // Tax on /pay, in basis points (500 = 5%).
    public int taxPayBps = 500;

    // Tax on the money of each wholesale delivery, in basis points.
    public int taxDealBps = 500;

    // Tax on a player-to-player market purchase, in basis points.
    public int taxPurchaseBps = 500;

    // Tax on each recurring bill charge, in basis points.
    public int taxBillBps = 500;

    // Tax on the interest portion of a bond redemption, in basis points.
    public int taxBondBps = 500;

    // Tax on the interest portion of a loan payment between players, in basis points.
    public int taxLoanBps = 500;

    // Whether the bank lends Treasury money to players.
    public boolean bankLoansEnabled = true;

    // Most bank loan principal a player in good standing may owe at once, in Pice.
    public long bankLoanMaxPice = 100000L;

    // Most bank loan principal any other player may owe at once, in Pice.
    public long bankLoanBasicMaxPice = 20000L;

    // Wallet balance in Pice that good standing with the bank needs.
    public long bankLoanStandingBalancePice = 50000L;

    // Past transactions of the standing size that good standing with the bank needs.
    public int bankLoanStandingTransactions = 5;

    // Gross Pice a past transaction needs to count toward good standing.
    public long bankLoanStandingTransactionPice = 10000L;

    // Interest the bank charges on the principal with every installment, in basis points.
    public int bankLoanRateBps = 300;

    // Days between bank loan installments: 7 for weekly or 30 for monthly.
    public int bankLoanPeriodDays = 7;

    // Most installments a bank loan may be spread over.
    public int bankLoanMaxInstallments = 12;

    // Daily growth of a missed bank loan payment, in basis points.
    public int bankLoanLateBps = 100;

    // Entries kept per history category before the oldest is dropped.
    public int historyPerCategory = 250;

    // Percent interest paid on a stored bank balance each interest tick.
    public int bankInterestPercent = 2;

    // In-game days between bank interest ticks.
    public int bankInterestDays = 30;

    // Library stock of an item at which the server's sell price halves, or 0 for a flat price.
    public long serverSellHalfStock = 256L;

    // Every settable key, for command autocomplete and validation.
    public static final java.util.List<String> KEYS = java.util.List.of(
        "maxBalance",
        "startingBalance",
        "payEnabled",
        "dealEnabled",
        "dealTimeoutTicks",
        "wholesaleOrderDays",
        "marketEnabled",
        "walletHudEnabled",
        "piceToColtRatio",
        "bankRange",
        "bankOccupancyRange",
        "depotRange",
        "shopOwnerRange",
        "shopMarketRange",
        "shopVerticalRange",
        "shopSetupFeePice",
        "displayDepotRange",
        "displayMannequinFeePice",
        "displayFrameFeePice",
        "displayShelfFeePice",
        "displayShowcaseFeePice",
        "taxEnabled",
        "taxPayBps",
        "taxDealBps",
        "taxPurchaseBps",
        "taxBillBps",
        "taxBondBps",
        "taxLoanBps",
        "bankLoansEnabled",
        "bankLoanMaxPice",
        "bankLoanBasicMaxPice",
        "bankLoanStandingBalancePice",
        "bankLoanStandingTransactions",
        "bankLoanStandingTransactionPice",
        "bankLoanRateBps",
        "bankLoanPeriodDays",
        "bankLoanMaxInstallments",
        "bankLoanLateBps",
        "historyPerCategory",
        "bankInterestPercent",
        "bankInterestDays",
        "serverSellHalfStock");

    // Applies a value to a named field, returning false for an unknown key or unparseable value, and saves on success.
    public boolean set(String key, String value) {
        try {
            switch (key) {
                case "maxBalance" -> this.maxBalance = Long.parseLong(value);
                case "startingBalance" -> this.startingBalance = Long.parseLong(value);
                case "payEnabled" -> this.payEnabled = Boolean.parseBoolean(value);
                case "dealEnabled" -> this.dealEnabled = Boolean.parseBoolean(value);
                case "dealTimeoutTicks" -> this.dealTimeoutTicks = Integer.parseInt(value);
                case "wholesaleOrderDays" -> this.wholesaleOrderDays = Integer.parseInt(value);
                case "marketEnabled" -> this.marketEnabled = Boolean.parseBoolean(value);
                case "walletHudEnabled" -> this.walletHudEnabled = Boolean.parseBoolean(value);
                case "piceToColtRatio" -> this.piceToColtRatio = Integer.parseInt(value);
                case "bankRange" -> this.bankRange = Integer.parseInt(value);
                case "bankOccupancyRange" -> this.bankOccupancyRange = Integer.parseInt(value);
                case "depotRange" -> this.depotRange = Integer.parseInt(value);
                case "shopOwnerRange" -> this.shopOwnerRange = Integer.parseInt(value);
                case "shopMarketRange" -> this.shopMarketRange = Integer.parseInt(value);
                case "shopVerticalRange" -> this.shopVerticalRange = Integer.parseInt(value);
                case "shopSetupFeePice" -> this.shopSetupFeePice = Long.parseLong(value);
                case "displayDepotRange" -> this.displayDepotRange = Integer.parseInt(value);
                case "displayMannequinFeePice" -> this.displayMannequinFeePice = Long.parseLong(value);
                case "displayFrameFeePice" -> this.displayFrameFeePice = Long.parseLong(value);
                case "displayShelfFeePice" -> this.displayShelfFeePice = Long.parseLong(value);
                case "displayShowcaseFeePice" -> this.displayShowcaseFeePice = Long.parseLong(value);
                case "taxEnabled" -> this.taxEnabled = Boolean.parseBoolean(value);
                case "taxPayBps" -> this.taxPayBps = Integer.parseInt(value);
                case "taxDealBps" -> this.taxDealBps = Integer.parseInt(value);
                case "taxPurchaseBps" -> this.taxPurchaseBps = Integer.parseInt(value);
                case "taxBillBps" -> this.taxBillBps = Integer.parseInt(value);
                case "taxBondBps" -> this.taxBondBps = Integer.parseInt(value);
                case "taxLoanBps" -> this.taxLoanBps = Integer.parseInt(value);
                case "bankLoansEnabled" -> this.bankLoansEnabled = Boolean.parseBoolean(value);
                case "bankLoanMaxPice" -> this.bankLoanMaxPice = Long.parseLong(value);
                case "bankLoanBasicMaxPice" -> this.bankLoanBasicMaxPice = Long.parseLong(value);
                case "bankLoanStandingBalancePice" -> this.bankLoanStandingBalancePice = Long.parseLong(value);
                case "bankLoanStandingTransactions" ->
                    this.bankLoanStandingTransactions = Integer.parseInt(value);
                case "bankLoanStandingTransactionPice" ->
                    this.bankLoanStandingTransactionPice = Long.parseLong(value);
                case "bankLoanRateBps" -> this.bankLoanRateBps = Integer.parseInt(value);
                case "bankLoanPeriodDays" -> this.bankLoanPeriodDays = Integer.parseInt(value);
                case "bankLoanMaxInstallments" -> this.bankLoanMaxInstallments = Integer.parseInt(value);
                case "bankLoanLateBps" -> this.bankLoanLateBps = Integer.parseInt(value);
                case "historyPerCategory" -> this.historyPerCategory = Integer.parseInt(value);
                case "bankInterestPercent" -> this.bankInterestPercent = Integer.parseInt(value);
                case "bankInterestDays" -> this.bankInterestDays = Integer.parseInt(value);
                case "serverSellHalfStock" -> this.serverSellHalfStock = Long.parseLong(value);
                default -> {
                    return false;
                }
            }
        } catch (NumberFormatException e) {
            return false;
        }
        save();
        return true;
    }

    // A single-line dump of every field, for the config command with no value.
    public String describe() {
        return "maxBalance=" + maxBalance
            + ", startingBalance=" + startingBalance
            + ", payEnabled=" + payEnabled
            + ", dealEnabled=" + dealEnabled
            + ", dealTimeoutTicks=" + dealTimeoutTicks
            + ", wholesaleOrderDays=" + wholesaleOrderDays
            + ", marketEnabled=" + marketEnabled
            + ", walletHudEnabled=" + walletHudEnabled
            + ", piceToColtRatio=" + piceToColtRatio
            + ", bankRange=" + bankRange
            + ", bankOccupancyRange=" + bankOccupancyRange
            + ", depotRange=" + depotRange
            + ", shopOwnerRange=" + shopOwnerRange
            + ", shopMarketRange=" + shopMarketRange
            + ", shopVerticalRange=" + shopVerticalRange
            + ", shopSetupFeePice=" + shopSetupFeePice
            + ", displayDepotRange=" + displayDepotRange
            + ", displayMannequinFeePice=" + displayMannequinFeePice
            + ", displayFrameFeePice=" + displayFrameFeePice
            + ", displayShelfFeePice=" + displayShelfFeePice
            + ", displayShowcaseFeePice=" + displayShowcaseFeePice
            + ", taxEnabled=" + taxEnabled
            + ", taxPayBps=" + taxPayBps
            + ", taxDealBps=" + taxDealBps
            + ", taxPurchaseBps=" + taxPurchaseBps
            + ", taxBillBps=" + taxBillBps
            + ", taxBondBps=" + taxBondBps
            + ", taxLoanBps=" + taxLoanBps
            + ", bankLoansEnabled=" + bankLoansEnabled
            + ", bankLoanMaxPice=" + bankLoanMaxPice
            + ", bankLoanBasicMaxPice=" + bankLoanBasicMaxPice
            + ", bankLoanStandingBalancePice=" + bankLoanStandingBalancePice
            + ", bankLoanStandingTransactions=" + bankLoanStandingTransactions
            + ", bankLoanStandingTransactionPice=" + bankLoanStandingTransactionPice
            + ", bankLoanRateBps=" + bankLoanRateBps
            + ", bankLoanPeriodDays=" + bankLoanPeriodDays
            + ", bankLoanMaxInstallments=" + bankLoanMaxInstallments
            + ", bankLoanLateBps=" + bankLoanLateBps
            + ", historyPerCategory=" + historyPerCategory
            + ", bankInterestPercent=" + bankInterestPercent
            + ", bankInterestDays=" + bankInterestDays
            + ", serverSellHalfStock=" + serverSellHalfStock;
    }

    public static EconomyConfig load() {
        Path path = configPath();
        if (!Files.exists(path)) {
            EconomyConfig fresh = new EconomyConfig();
            fresh.save();
            return fresh;
        }

        try {
            EconomyConfig loaded = GSON.fromJson(Files.readString(path), EconomyConfig.class);
            return loaded != null ? loaded : new EconomyConfig();
        } catch (IOException e) {
            MmsEconomy.LOGGER.error("Failed to read {}, using defaults", FILE_NAME, e);
            return new EconomyConfig();
        }
    }

    public void save() {
        try {
            Files.writeString(configPath(), GSON.toJson(this));
        } catch (IOException e) {
            MmsEconomy.LOGGER.error("Failed to write {}", FILE_NAME, e);
        }
    }

    private static Path configPath() {
        return FabricLoader.getInstance().getConfigDir().resolve(FILE_NAME);
    }
}
