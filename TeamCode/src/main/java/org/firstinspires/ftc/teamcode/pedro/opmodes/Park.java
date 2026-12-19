package org.firstinspires.ftc.teamcode.pedro.opmodes;

import com.qualcomm.robotcore.eventloop.opmode.Autonomous;
import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.util.ElapsedTime;

import org.firstinspires.ftc.teamcode.pedro.mechanisms.kentProgBoard;

import java.util.Locale;

@Autonomous(name = "park", group = "Autonomous")
public class Park extends LinearOpMode {

    kentProgBoard board = new kentProgBoard();

    // Set shooter power to match TeleOp (0.385)
    private static final double AUTO_SHOOTER_POWER = 0.405;

    // Drive Wheel Diameter (96mm goBILDA mecanum wheels)
    private static final double WHEEL_DIAMETER_MM = 96.0;

    @Override
    public void runOpMode() throws InterruptedException {
        // Initialize hardware & IMU
        board.init(hardwareMap);

        telemetry.addData("Status", "Initialized");
        telemetry.update();

        waitForStart();

        if(opModeIsActive()) {
            moveInchesPID(-.5,-.2,0,20,.02,1.5);
        }
    }


        private double inchesToRotations(double inches) {
            double wheelCircumferenceInches = (WHEEL_DIAMETER_MM / 25.4) * Math.PI;
            return inches / wheelCircumferenceInches;
        }

        private void moveInchesPID(double straight, double strafe, double targetHeading, double distanceInches, double kP, double timeoutSec) {
            double deltaRotations = inchesToRotations(distanceInches);
            moveEncodersPID(straight, strafe, targetHeading, deltaRotations, kP, timeoutSec);
        }

        private void moveEncodersPID(double straight, double strafe, double targetHeading, double deltaRotations, double kP, double timeoutSec) {
            double startRotations = board.getMotorRotations();
            ElapsedTime timer = new ElapsedTime();

            while (opModeIsActive() && Math.abs(board.getMotorRotations() - startRotations) < deltaRotations && timer.seconds() < timeoutSec) {
                board.movePID(straight, strafe, targetHeading, kP);
                telemetry.addData("Heading", board.getHeading());
                telemetry.addData("Target Rotations", deltaRotations);
                telemetry.addData("Current Rotations", String.format(Locale.US, "%.2f", Math.abs(board.getMotorRotations() - startRotations)));
                telemetry.update();
            }

            board.move(0, 0, 0); // Stop drive motors
            sleep(200);          // Settle momentum
        }
    }


