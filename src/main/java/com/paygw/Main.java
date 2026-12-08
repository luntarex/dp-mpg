package com.paygw;

import com.paygw.cli.PaymentCli;
import com.paygw.gateway.SystemAssembler;

import java.time.Clock;
import java.util.Scanner;

/** Entry point: builds the system and starts the command-line interface. */
public class Main {
    public static void main(String[] args) {
        Clock clock = Clock.systemDefaultZone();
        new PaymentCli(SystemAssembler.build(clock), clock, new Scanner(System.in), System.out).run();
    }
}
