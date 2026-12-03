package org.firstinspires.ftc.teamcode.pedro.opmodes;

import com.qualcomm.robotcore.eventloop.opmode.Autonomous;
import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.util.ElapsedTime;

import org.firstinspires.ftc.teamcode.pedro.mechanisms.kentProgBoard;

@Autonomous(name = "Simple Leave Auto", group = "Autonomous")
public class SimpleLeaveAuto extends LinearOpMode {
    kentProgBoard board = new kentProgBoard();

    // Set shooter power to match TeleOp (0.383)
    private static final double AUTO_SHOOTER_POWER = 0.383;

    @Override
    public void runOpMode() throws InterruptedException {
        // Initialize hardware & IMU
        board.init(hardwareMap);

        telemetry.addData("Status", "Initialized");
        telemetry.update();

        waitForStart();

        if (opModeIsActive()) {
            double targetRPM = AUTO_SHOOTER_POWER * kentProgBoard.MAX_MOTOR_RPM;

            telemetry.addData("Status", "Spinning up shooter");
            telemetry.update();

            // 1. Command shooter to spin up matching target RPM
            board.shootPercentageRPM(AUTO_SHOOTER_POWER);

            // 2. Wait until flywheel reaches at least 95% of target RPM
            ElapsedTime timer = new ElapsedTime();
            while (opModeIsActive() && board.getShooterRPM() < (targetRPM * 0.95) && timer.seconds() < 3.0) {
                telemetry.addData("Target RPM", targetRPM);
                telemetry.addData("Actual RPM", board.getShooterRPM());
                telemetry.addData("Heading", board.getHeading());
                telemetry.update();
                sleep(20);
            }

            // 3. Smooth Shot 1: Open blocker and run transfer
            // Uses an 88% threshold while firing to prevent stuttering/pulsing
            telemetry.addData("Status", "Firing Shot 1");
            telemetry.update();
            board.transferBlock(0.26);

            ElapsedTime fireTimer = new ElapsedTime();
            while (opModeIsActive() && fireTimer.seconds() < 2.5) {
                double actualRPM = board.getShooterRPM();
                if (actualRPM >= (targetRPM * 0.88)) {
                    board.transfer(0.35); // Smooth continuous transfer power
                    board.intake(0.10);
                } else {
                    board.transfer(0);    // Only pause if severely bogged down
                    board.intake(0);
                }
                sleep(20);
            }

            // 4. Stop shooter and transfer completely
            board.transfer(0);
            board.intake(0);
            board.stopShooter();

            // Allow flywheel to coast down to a complete standstill so vibration stops
            telemetry.addData("Status", "Waiting for shooter flywheel to stop...");
            telemetry.update();
            sleep(500);

            // Zero the IMU on a stationary robot
            board.resetHeading();

            // 5. Drive forward with IMU Heading PID (Holding 0.0°)
            telemetry.addData("Status", "Driving Forward (0.0° Locked)");
            telemetry.update();

            ElapsedTime driveTimer = new ElapsedTime();
            while (opModeIsActive() && driveTimer.milliseconds() < 200) {
                board.movePID(-0.5, 0, 0.0, 0.02);
                telemetry.addData("Heading", board.getHeading());
                telemetry.update();
            }
            board.move(0, 0, 0); // Stop drive
            sleep(100);          // Settle momentum

            // 6. Turn Left to 90°
            telemetry.addData("Status", "Turning Left (Target 90°)");
            telemetry.update();

            ElapsedTime turnTimer = new ElapsedTime();
            while (opModeIsActive() && turnTimer.milliseconds() < 2500) {
                board.movePID(0.0, 0, 90.0, 0.03);
                telemetry.addData("Heading", board.getHeading());
                telemetry.update();
            }
            board.move(0, 0, 0); // Stop turn
            sleep(300);          // Settle momentum

            // 7. Align / Strafe sideways holding 90.0°
            telemetry.addData("Status", "Aligning / Strafing (90.0° Locked)");
            telemetry.update();

            ElapsedTime alignTimer = new ElapsedTime();
            while (opModeIsActive() && alignTimer.milliseconds() < 300) {
                board.movePID(0.0, 0.5, 90.0, 0.03);
                telemetry.addData("Heading", board.getHeading());
                telemetry.update();
            }
            board.move(0, 0, 0); // Stop strafe
            sleep(300);          // Settle momentum

            // 8. Drive forward with intake running holding 90.0°
            telemetry.addData("Status", "Driving & Intaking (90.0° Locked)");
            telemetry.update();

            ElapsedTime driveTimer2 = new ElapsedTime();
            while (opModeIsActive() && driveTimer2.milliseconds() < 1900) {
                board.movePID(-0.8, 0, 90.0, 0.02);
                board.intake(0.45);
                telemetry.addData("Heading", board.getHeading());
                telemetry.update();
            }
            board.move(0, 0, 0); // Stop drive
            sleep(300);

            ElapsedTime driveTimerReverse = new ElapsedTime();
            while (opModeIsActive() && driveTimerReverse.milliseconds() < 1300) {
                board.movePID(0.5, 0, 90.0, 0.02);
                board.intake(0.15);
                telemetry.addData("Heading", board.getHeading());
                telemetry.update();
            }
            board.move(0, 0, 0); // Stop drive
            board.intake(0);     // Stop intake
            sleep(300);

            ElapsedTime turnTimer2 = new ElapsedTime();
            while (opModeIsActive() && turnTimer2.milliseconds() < 1500) {
                board.movePID(0, 0, 0, 0.02);
                telemetry.addData("Heading", board.getHeading());
                telemetry.update();
            }

            board.move(0, 0, 0); // Stop drive
            board.intake(0);     // Stop intake
            sleep(300);

            ElapsedTime driveTimer3 = new ElapsedTime();
            while (opModeIsActive() && driveTimer3.milliseconds() < 500) {
                board.movePID(0.5, 0, 0.0, 0.02);
                board.intake(0.10);
                telemetry.addData("Heading", board.getHeading());
                telemetry.update();
            }
            board.move(0, 0, 0); // Stop drive
            board.intake(0);     // Stop intake
            sleep(300);

            // 9. Second Shot: Smooth Firing
            board.shootPercentageRPM(AUTO_SHOOTER_POWER);

            ElapsedTime shootTimer = new ElapsedTime();
            while (opModeIsActive() && board.getShooterRPM() < (targetRPM * 0.95) && shootTimer.seconds() < 3.0) {
                telemetry.addData("Target RPM", targetRPM);
                telemetry.addData("Actual RPM", board.getShooterRPM());
                telemetry.addData("Heading", board.getHeading());
                telemetry.update();
                sleep(20);
            }

            telemetry.addData("Status", "Firing Shot 2");
            telemetry.update();
            board.transferBlock(0.26);

            ElapsedTime fireTimer2 = new ElapsedTime();
            while (opModeIsActive() && fireTimer2.seconds() < 2.5) {
                double actualRPM = board.getShooterRPM();
                if (actualRPM >= (targetRPM * 0.88)) {
                    board.transfer(0.35); // Smooth continuous transfer power
                    board.intake(0.25);
                } else {
                    board.transfer(0);    // Only pause if severely bogged down
                    board.intake(0);
                }
                sleep(20);
            }

            board.transfer(0);
            board.intake(0);
            board.stopShooter();
            board.resetHeading();
            board.transferBlock(0);

            // 10. Park/Leave Movements
            ElapsedTime driveTimer4 = new ElapsedTime();
            while (opModeIsActive() && driveTimer4.milliseconds() < 200) {
                board.movePID(-0.5, 0, 0.0, 0.02);
                telemetry.addData("Heading", board.getHeading());
                telemetry.update();
            }
            board.move(0, 0, 0); // Stop drive
            sleep(300);          // Settle momentum

            ElapsedTime driveTimer5 = new ElapsedTime();
            while (opModeIsActive() && driveTimer5.milliseconds() < 2000) {
                board.movePID(0, 0.5, 0.0, 0.02);
                telemetry.addData("Heading", board.getHeading());
                telemetry.update();
            }
            board.move(0, 0, 0); // Stop drive
            sleep(300);          // Settle momentum

            ElapsedTime driveTimer6 = new ElapsedTime();
            while (opModeIsActive() && driveTimer6.milliseconds() < 2500) {
                board.movePID(-1, 0, 0.0, 0.02);
                telemetry.addData("Heading", board.getHeading());
                telemetry.update();
            }
            board.move(0, 0, 0); // Stop drive
            sleep(300);          // Settle momentum

            ElapsedTime driveTimer7 = new ElapsedTime();
            while (opModeIsActive() && driveTimer7.milliseconds() < 700) {
                board.movePID(0, 0.5, 0.0, 0.02);
                telemetry.addData("Heading", board.getHeading());
                telemetry.update();
            }
            board.move(0, 0, 0); // Stop drive
            sleep(300);          // Settle momentum

            telemetry.addData("Status", "Finished");
            telemetry.update();
        }
    }
}
