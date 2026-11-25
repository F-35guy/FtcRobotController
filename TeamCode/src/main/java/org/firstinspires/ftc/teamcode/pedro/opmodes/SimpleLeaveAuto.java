package org.firstinspires.ftc.teamcode.pedro.opmodes;

import com.qualcomm.robotcore.eventloop.opmode.Autonomous;
import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.util.ElapsedTime;

import org.firstinspires.ftc.teamcode.pedro.mechanisms.kentProgBoard;

@Autonomous(name = "Simple Leave Auto", group = "Autonomous")
public class SimpleLeaveAuto extends LinearOpMode {
    kentProgBoard board = new kentProgBoard();

    @Override
    public void runOpMode() throws InterruptedException {
        // Initialize the motors using the hardware map
        board.init(hardwareMap);

        telemetry.addData("Status", "Initialized");
        telemetry.update();

        // Wait for the game to start (driver presses PLAY)
        waitForStart();

        if (opModeIsActive()) {
            telemetry.addData("Status", "Running - Spinning up shooter");
            telemetry.update();

            // 1. Command shooter to spin up to 30% (1800 RPM)
            board.shootPercentageRPM(0.35);

            // 2. Wait until motor reaches target RPM (1800 RPM within ±3.5%), or timeout after 2.0s
            ElapsedTime timer = new ElapsedTime();
            while (opModeIsActive() && !board.isShooterAtRPM(1800, 0.035) && timer.seconds() < 3.5) {
                telemetry.addData("Target RPM", 2100);
                telemetry.addData("Actual RPM", board.getShooterRPM());
                telemetry.update();
                sleep(40);
            }

            // 3. Fire: open blocker and run transfer
            telemetry.addData("Status", "Firing!");
            telemetry.update();
            board.transferBlock(0.26);
            board.transfer(0.25);

            // Wait for transfer to feed ring into shooter
            sleep(2500);

            // 4. Stop shooter and transfer
            board.transfer(0);
            board.stopShooter();

            // 5. Drive forward at 50% power
            board.intake(0);
            board.move(-0.5, 0, 0);

            // Wait for movement
            sleep(500);

            // Stop movement
            board.move(0, 0, 0);

            sleep(500);
            board.move(0, -1, 0);

            sleep(900);

            board.move(0, 0, 0);

            telemetry.addData("Status", "Finished");
            telemetry.update();
        }
    }
}
